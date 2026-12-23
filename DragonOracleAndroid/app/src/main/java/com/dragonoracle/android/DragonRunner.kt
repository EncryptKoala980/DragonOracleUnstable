package com.dragonoracle.android

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Rect
import org.opencv.android.OpenCVLoader
import org.opencv.core.Mat
import java.util.concurrent.atomic.AtomicReference
import kotlin.concurrent.thread

object DragonRunner {
    data class State(val tiles:List<DragonEngine.Tile>,val memory:Map<Int,Int>,val matched:Set<Int>,val active:Set<Int>,val line:FloatArray?=null)
    val snapshot=AtomicReference<State?>(null)
    @Volatile private var running=false;@Volatile var mode="blind";@Volatile var threshold=.88;@Volatile var waitSeconds=.40;@Volatile var delaySeconds=.10;@Volatile var autoLoop=true
    fun toggle(c:Context){if(running){running=false}else{running=true;thread(name="DragonEngine"){runLoop()}}}
    fun reset(){snapshot.set(null)}
    private fun runLoop(){if(!OpenCVLoader.initLocal()) {running=false;return}
        var round=0
        while(running){round++;val bmp=awaitFrame()?:continue;val mat=DragonEngine.bitmapToBgr(bmp);bmp.recycle();val tiles=DragonEngine.detectTiles(mat)
            if(tiles.isEmpty()){mat.release();if(!autoLoop)break;sleep(500);continue}
            if(mode=="preview") preview(mat,tiles) else blind(mat,tiles)
            mat.release();if(!autoLoop)break;sleep(800)
        };running=false
    }
    private fun preview(initial:Mat,tiles:List<DragonEngine.Tile>){
        val feats=tiles.map{t->DragonEngine.feature(initial.submat(org.opencv.core.Rect(t.x,t.y,t.w,t.h)))}
        val pairs=DragonEngine.pair(feats);snapshot.set(State(tiles, pairs.flatMapIndexed{n,p->listOf(p.a to n,p.b to n)}.toMap(), emptySet(),emptySet()))
        val deadline=System.currentTimeMillis()+10000
        while(running&&System.currentTimeMillis()<deadline){val f=frameMat()?:break;val down=tiles.count{t->val r=clip(f,t);val v=DragonEngine.faceDown(r);r.release();v};f.release();if(down>=tiles.size*.6)break;sleep(100)}
        pairs.forEachIndexed{idx,p->if(!running)return;tap(tiles[p.a]);sleep((delaySeconds*1000).toLong());tap(tiles[p.b]);sleep((delaySeconds*1000).toLong());snapshot.set(State(tiles,snapshot.get()?.memory?:emptyMap(),(snapshot.get()?.matched?:emptySet())+p.a+p.b,setOf(p.a,p.b),floatArrayOf(tiles[p.a].cx.toFloat(),tiles[p.a].cy.toFloat(),tiles[p.b].cx.toFloat(),tiles[p.b].cy.toFloat())))}
        snapshot.set(State(tiles,snapshot.get()?.memory?:emptyMap(),tiles.indices.toSet(),emptySet()))
    }
    private fun blind(initial:Mat,tiles:List<DragonEngine.Tile>){
        val memory=HashMap<Int,Int>();val prototypes=ArrayList<DragonEngine.Feature>();val matched=HashSet<Int>()
        snapshot.set(State(tiles,memory,matched,emptySet()))
        var turns=0
        while(running&&turns++<200&&matched.size<tiles.size-1){
            val known=memory.entries.groupBy{it.value}.values.firstOrNull{g->g.count{it.key !in matched}>=2}
            if(known!=null){val ids=known.filter{it.key !in matched}.take(2).map{it.key};tap(tiles[ids[0]]);sleep(110);tap(tiles[ids[1]]);sleep((waitSeconds*1000+220).toLong());matched.addAll(ids);snapshot.set(State(tiles,memory.toMap(),matched.toSet(),emptySet()));continue}
            val a=tiles.indices.firstOrNull{it !in matched&&it !in memory}?:tiles.indices.firstOrNull{it !in matched}?:break
            tap(tiles[a]);sleep((waitSeconds*1000).toLong());val f=frameMat()?:continue;val r=clip(f,tiles[a]);f.release();val fa=DragonEngine.feature(r);r.release()
            val best=prototypes.indices.filter{DragonEngine.compatible(fa,prototypes[it])}.maxByOrNull{DragonEngine.similarity(fa,prototypes[it])}
            val id=if(best!=null&&DragonEngine.similarity(fa,prototypes[best])>=threshold)best else prototypes.size.also{prototypes.add(fa)}
            memory[a]=id
            val b=memory.entries.firstOrNull{it.value==id&&it.key!=a&&it.key !in matched}?.key ?: tiles.indices.firstOrNull{it!=a&&it !in matched&&it !in memory} ?: break
            snapshot.set(State(tiles,memory.toMap(),matched.toSet(),setOf(a,b)));tap(tiles[b]);sleep((waitSeconds*1000).toLong());val fb=frameMat()
            if(fb!=null){val rb=clip(fb,tiles[b]);fb.release();val featureB=DragonEngine.feature(rb);rb.release();val bestB=prototypes.indices.filter{DragonEngine.compatible(featureB,prototypes[it])}.maxByOrNull{DragonEngine.similarity(featureB,prototypes[it])};val idB=if(bestB!=null&&DragonEngine.similarity(featureB,prototypes[bestB])>=threshold)bestB else prototypes.size.also{prototypes.add(featureB)};memory[b]=idB;if(id==idB){matched.add(a);matched.add(b);sleep(220)}else sleep((waitSeconds*1000+320).toLong())}
            snapshot.set(State(tiles,memory.toMap(),matched.toSet(),emptySet()))
        }
    }
    private fun clip(m:Mat,t:DragonEngine.Tile):Mat=m.submat(org.opencv.core.Rect(t.x.coerceIn(0,m.cols()-1),t.y.coerceIn(0,m.rows()-1),t.w.coerceAtMost(m.cols()-t.x).coerceAtLeast(1),t.h.coerceAtMost(m.rows()-t.y).coerceAtLeast(1)))
    private fun frameMat():Mat?{val b=awaitFrame()?:return null;val m=DragonEngine.bitmapToBgr(b);b.recycle();return m}
    private fun awaitFrame():Bitmap?{repeat(20){if(!running)return null;DragonOracleFrameWait.sleep(100);CaptureService.latest.get()?.let{return Bitmap.createBitmap(it)}};return null}
    private fun tap(t:DragonEngine.Tile){DragonAccessibilityService.instance?.tap(t.cx.toFloat(),t.cy.toFloat())}
    private fun sleep(ms:Long){try{Thread.sleep(ms)}catch(_:InterruptedException){}}
}
private object DragonOracleFrameWait{fun sleep(ms:Long)=Thread.sleep(ms)}
