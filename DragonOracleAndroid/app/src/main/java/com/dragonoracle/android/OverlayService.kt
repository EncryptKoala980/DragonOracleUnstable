package com.dragonoracle.android

import android.app.Service
import android.content.Intent
import android.graphics.*
import android.os.IBinder
import android.view.*
import android.widget.*
import java.util.concurrent.atomic.AtomicReference

class OverlayService:Service(){
    private lateinit var wm:WindowManager;private lateinit var visual:OverlayView;private lateinit var panel:LinearLayout
    override fun onBind(intent:Intent?)=null
    override fun onCreate(){super.onCreate();wm=getSystemService(WINDOW_SERVICE) as WindowManager
        visual=OverlayView();val full=WindowManager.LayoutParams(-1,-1,WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,PixelFormat.TRANSLUCENT);wm.addView(visual,full)
        panel=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(12,8,12,8);setBackgroundColor(0xDD17202A.toInt())}
        val p=WindowManager.LayoutParams(WindowManager.LayoutParams.WRAP_CONTENT,WindowManager.LayoutParams.WRAP_CONTENT,WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,PixelFormat.TRANSLUCENT).apply{gravity=Gravity.TOP or Gravity.END;x=12;y=80}
        val title=TextView(this).apply{text="DRAGON ORACLE";setTextColor(Color.WHITE);textSize=13f};panel.addView(title)
        fun btn(s:String,fn:()->Unit){panel.addView(Button(this).apply{text=s;setOnClickListener{fn()}})}
        btn("▶ / ■ Bắt đầu – Dừng"){DragonRunner.toggle(this)};btn("Reset"){DragonRunner.reset()};btn("Ẩn bảng"){panel.visibility=View.GONE}
        btn("Hiện bảng"){panel.visibility=View.VISIBLE}
        wm.addView(panel,p)
    }
    override fun onDestroy(){if(::visual.isInitialized)wm.removeView(visual);if(::panel.isInitialized)wm.removeView(panel);super.onDestroy()}
    inner class OverlayView:View(this){private val paint=Paint(3)
        override fun onDraw(c:Canvas){super.onDraw(c);val s=DragonRunner.snapshot.get()?:return
            s.tiles.forEachIndexed{i,t->if(i in s.matched)return@forEachIndexed
                paint.color=when{i in s.active->Color.CYAN;s.memory[i]!=null->colorFor(s.memory[i]!!);else->0xFFFFAA00.toInt()};paint.style=Paint.Style.STROKE;paint.strokeWidth=3f;c.drawRect(t.x.toFloat(),t.y.toFloat(),(t.x+t.w).toFloat(),(t.y+t.h).toFloat(),paint)
                paint.style=Paint.Style.FILL;c.drawText(s.memory[i]?.let{label(it)}?:"?",t.x+5f,t.y+22f,paint)
            }
            s.line?.let{paint.color=Color.CYAN;paint.strokeWidth=4f;paint.style=Paint.Style.STROKE;c.drawLine(it[0],it[1],it[2],it[3],paint)}
            postInvalidateDelayed(180)
        }
        private fun colorFor(i:Int)=Color.HSVToColor(floatArrayOf(((i*97)%360).toFloat(),.8f,.95f))
        private fun label(n:Int):String{var x=n;val b=StringBuilder();do{b.insert(0,('A'.code+x%26).toChar());x=x/26-1}while(x>=0);return b.toString()}
    }
}
