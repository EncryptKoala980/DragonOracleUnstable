package com.dragonoracle.android

import android.graphics.Bitmap
import org.opencv.android.Utils
import org.opencv.core.*
import org.opencv.imgproc.Imgproc
import kotlin.math.*

/** Kotlin/OpenCV port of the original tile detector and visual matching primitives. */
object DragonEngine {
    data class Tile(val x:Int,val y:Int,val w:Int,val h:Int) { val cx get()=x+w/2; val cy get()=y+h/2 }
    data class Feature(val vector:FloatArray,val hue:Double,val sat:Double,val achromatic:Boolean)
    data class Pairing(val a:Int,val b:Int,val similarity:Double)

    fun bitmapToBgr(bitmap: Bitmap): Mat {
        val rgba=Mat(); Utils.bitmapToMat(bitmap,rgba)
        val bgr=Mat(); Imgproc.cvtColor(rgba,bgr,Imgproc.COLOR_RGBA2BGR); rgba.release(); return bgr
    }

    fun detectTiles(frame:Mat,minArea:Double=1200.0,maxArea:Double=45000.0):List<Tile> {
        val hsv=Mat(); Imgproc.cvtColor(frame,hsv,Imgproc.COLOR_BGR2HSV)
        val mask=Mat(); Core.inRange(hsv,Scalar(12.0,35.0,130.0),Scalar(36.0,255.0,255.0),mask)
        val kernel=Imgproc.getStructuringElement(Imgproc.MORPH_RECT,Size(5.0,5.0))
        val closed=Mat(); Imgproc.morphologyEx(mask,closed,Imgproc.MORPH_CLOSE,kernel,Point(-1.0,-1.0),2)
        val contours=ArrayList<MatOfPoint>(); Imgproc.findContours(closed,contours,Mat(),Imgproc.RETR_EXTERNAL,Imgproc.CHAIN_APPROX_SIMPLE)
        val out=contours.mapNotNull { c ->
            val area=Imgproc.contourArea(c); if(area !in minArea..maxArea) return@mapNotNull null
            val r=Imgproc.boundingRect(c); val ratio=r.width.toDouble()/r.height
            if(ratio in 0.72..1.38) Tile(r.x,r.y,r.width,r.height) else null
        }.sortedWith(compareBy<Tile>{(it.y/36)}.thenBy{it.x})
        hsv.release();mask.release();closed.release();kernel.release();contours.forEach{it.release()}
        if(out.isEmpty()) return out
        val medianH=out.map{it.h}.sorted()[out.size/2].toDouble(); val bucket=max(18.0,medianH*.6)
        val merged=ArrayList<Tile>()
        out.sortedWith(compareBy<Tile>{(it.y/bucket).toInt()}.thenBy{it.x}).forEach { b ->
            val p=merged.lastOrNull()
            if(p!=null && abs(b.x-p.x)<p.w*.45 && abs(b.y-p.y)<p.h*.45) {
                val x=min(b.x,p.x);val y=min(b.y,p.y);merged[merged.lastIndex]=Tile(x,y,max(b.x+b.w,p.x+p.w)-x,max(b.y+b.h,p.y+p.h)-y)
            } else merged.add(b)
        }
        return merged
    }

    fun feature(src:Mat):Feature {
        val x=(src.cols()*.21).toInt(); val y=(src.rows()*.21).toInt(); val w=max(1,(src.cols()*.58).toInt()); val h=max(1,(src.rows()*.58).toInt())
        val crop=src.submat(Rect(x,y,min(w,src.cols()-x),min(h,src.rows()-y)))
        val resized=Mat();Imgproc.resize(crop,resized,Size(32.0,32.0),0.0,0.0,Imgproc.INTER_AREA)
        val hsv=Mat();val lab=Mat();Imgproc.cvtColor(resized,hsv,Imgproc.COLOR_BGR2HSV);Imgproc.cvtColor(resized,lab,Imgproc.COLOR_BGR2Lab)
        val hs=ArrayList<Double>();val ss=ArrayList<Double>();var satAll=0.0
        for(r in 0 until hsv.rows()) for(c in 0 until hsv.cols()) { val p=hsv.get(r,c);satAll+=p[1];if(p[1]>45){hs.add(p[0]);ss.add(p[1])} }
        val ach=hs.size<30; val hue=if(ach)-1.0 else median(hs); val sat=if(ach)satAll/(32*32) else median(ss)
        val values=ArrayList<Double>(); val channels=ArrayList<DoubleArray>()
        val l=Array(32){DoubleArray(32)};val aa=Array(32){DoubleArray(32)};val bb=Array(32){DoubleArray(32)}
        var lm=0.0;var am=0.0;var bm=0.0
        for(r in 0..31)for(c in 0..31){val p=lab.get(r,c);l[r][c]=p[0];aa[r][c]=p[1];bb[r][c]=p[2];lm+=p[0];am+=p[1];bm+=p[2]}
        lm/=1024;am/=1024;bm/=1024
        var ls=0.0;var asd=0.0;var bsd=0.0
        for(r in 0..31)for(c in 0..31){ls+=(l[r][c]-lm).pow(2);asd+=(aa[r][c]-am).pow(2);bsd+=(bb[r][c]-bm).pow(2)}
        ls=sqrt(ls/1024)+1e-6;asd=sqrt(asd/1024)+1e-6;bsd=sqrt(bsd/1024)+1e-6
        for(r in 0..31)for(c in 0..31) values.add((l[r][c]-lm)/ls*.35)
        for(r in 0..31)for(c in 0..31) values.add((aa[r][c]-am)/asd*.65)
        for(r in 0..31)for(c in 0..31) values.add((bb[r][c]-bm)/bsd*.65)
        val norm=sqrt(values.sumOf{it*it})+1e-6
        val vec=FloatArray(values.size){(values[it]/norm).toFloat()}
        crop.release();resized.release();hsv.release();lab.release()
        return Feature(vec,hue,sat,ach)
    }
    private fun median(v:List<Double>):Double { val s=v.sorted();return s[s.size/2] }
    fun compatible(a:Feature,b:Feature,hueTol:Double=14.0,satTol:Double=58.0):Boolean {
        if(a.achromatic!=b.achromatic)return false
        if(!a.achromatic){val d=abs(a.hue-b.hue);if(min(d,180-d)>hueTol)return false}
        return abs(a.sat-b.sat)<=satTol
    }
    fun similarity(a:Feature,b:Feature):Double { var s=0.0;for(i in a.vector.indices)s+=a.vector[i]*b.vector[i];return s }
    fun pair(features:List<Feature>):List<Pairing> {
        val strict=ArrayList<Pairing>();val all=ArrayList<Pairing>()
        for(i in features.indices)for(j in i+1 until features.size){val p=Pairing(i,j,similarity(features[i],features[j]));all.add(p);if(compatible(features[i],features[j]))strict.add(p)}
        val used=HashSet<Int>();val result=ArrayList<Pairing>()
        for(p in strict.sortedByDescending{it.similarity})if(p.a !in used && p.b !in used){used.add(p.a);used.add(p.b);result.add(p)}
        for(p in all.sortedByDescending{it.similarity})if(p.a !in used && p.b !in used){used.add(p.a);used.add(p.b);result.add(p)}
        return result
    }
    fun faceDown(src:Mat):Boolean {
        val hsv=Mat();Imgproc.cvtColor(src,hsv,Imgproc.COLOR_BGR2HSV);val a=Mat();val b=Mat()
        Core.inRange(hsv,Scalar(0.0,110.0,110.0),Scalar(12.0,255.0,255.0),a);Core.inRange(hsv,Scalar(168.0,110.0,110.0),Scalar(180.0,255.0,255.0),b)
        val ratio=(Core.countNonZero(a)+Core.countNonZero(b)-countIntersection(a,b)).toDouble()/(src.rows()*src.cols()).coerceAtLeast(1)
        hsv.release();a.release();b.release();return ratio>.35
    }
    private fun countIntersection(a:Mat,b:Mat):Int {val c=Mat();Core.bitwise_and(a,b,c);val n=Core.countNonZero(c);c.release();return n}
}
