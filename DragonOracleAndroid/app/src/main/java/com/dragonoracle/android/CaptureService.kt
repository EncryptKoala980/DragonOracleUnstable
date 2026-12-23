package com.dragonoracle.android

import android.app.*
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.*
import android.util.DisplayMetrics
import android.view.WindowManager
import java.util.concurrent.atomic.AtomicReference

class CaptureService:Service(){
    private var projection:MediaProjection?=null;private var display:VirtualDisplay?=null;private var reader:ImageReader?=null
    override fun onBind(intent:Intent?)=null
    override fun onStartCommand(intent:Intent?,flags:Int,startId:Int):Int {
        createChannel();startForeground(41,Notification.Builder(this,"dragon_capture").setContentTitle("Dragon Oracle đang chạy").setSmallIcon(android.R.drawable.ic_menu_view).build())
        val code=intent?.getIntExtra("resultCode",Activity.RESULT_CANCELED)?:Activity.RESULT_CANCELED
        val data=intent?.getParcelableExtra<Intent>("data") ?: run{stopSelf();return START_NOT_STICKY}
        val mgr=getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        projection=mgr.getMediaProjection(code,data)
        projection?.registerCallback(object:MediaProjection.Callback(){override fun onStop(){stopSelf()}},Handler(Looper.getMainLooper()))
        val wm=getSystemService(WINDOW_SERVICE) as WindowManager;val metrics=DisplayMetrics();@Suppress("DEPRECATION") wm.defaultDisplay.getRealMetrics(metrics)
        val w=metrics.widthPixels;val h=metrics.heightPixels;val density=metrics.densityDpi
        reader=ImageReader.newInstance(w,h,android.graphics.PixelFormat.RGBA_8888,2)
        display=projection?.createVirtualDisplay("DragonOracleCapture",w,h,density,DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,reader?.surface,null,null)
        reader?.setOnImageAvailableListener({r->val img= r.acquireLatestImage()?:return@setOnImageAvailableListener
            try { val p=img.planes[0];val buffer=p.buffer;val pixelStride=p.pixelStride;val rowStride=p.rowStride;val rowPadding=rowStride-pixelStride*w
                val bmp=Bitmap.createBitmap(w+rowPadding/pixelStride,h,Bitmap.Config.ARGB_8888);bmp.copyPixelsFromBuffer(buffer)
                val cropped=Bitmap.createBitmap(bmp,0,0,w,h);bmp.recycle();latest.getAndSet(cropped)?.recycle()
            }catch(_:Throwable){}finally{img.close()}
        },Handler(Looper.getMainLooper()))
        return START_STICKY
    }
    private fun createChannel(){if(Build.VERSION.SDK_INT>=26)getSystemService(NotificationManager::class.java).createNotificationChannel(NotificationChannel("dragon_capture","Dragon Oracle capture",NotificationManager.IMPORTANCE_LOW))}
    override fun onDestroy(){display?.release();reader?.close();projection?.stop();latest.getAndSet(null)?.recycle();super.onDestroy()}
    companion object {@Volatile val latest=AtomicReference<Bitmap?>(null)}
}
