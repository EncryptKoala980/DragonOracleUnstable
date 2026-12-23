package com.dragonoracle.android

import android.app.*
import android.content.*
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.os.*
import android.provider.Settings
import android.view.Gravity
import android.widget.*

class MainActivity:Activity(){
    private val captureRequest=501
    override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState)
        val root=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(22,24,22,20)}
        root.addView(TextView(this).apply{text="DRAGON ORACLE";textSize=25f;setTextColor(0xff17202a.toInt())})
        root.addView(TextView(this).apply{text="Android Native · OpenCV · Floating Overlay";textSize=13f})
        root.addView(space())
        root.addView(TextView(this).apply{text="CHẾ ĐỘ HOẠT ĐỘNG";textSize=14f})
        val mode=RadioGroup(this).apply{orientation=RadioGroup.VERTICAL}
        val blind=RadioButton(this).apply{id=1;text="Blind Memory – Lật và tự ghi nhớ"};val preview=RadioButton(this).apply{id=2;text="Preview Memory – Quét trước khi lật"}
        mode.addView(blind);mode.addView(preview);blind.isChecked=true
        mode.setOnCheckedChangeListener{_,id->DragonRunner.mode=if(id==2)"preview" else "blind"};root.addView(mode)
        root.addView(space())
        root.addView(TextView(this).apply{text="NGƯỠNG TƯƠNG ĐỒNG: 0.88"})
        val th=SeekBar(this).apply{max=28;progress=18};root.addView(th);th.setOnSeekBarChangeListener(listener{DragonRunner.threshold=.70+it/100.0})
        root.addView(TextView(this).apply{text="CHỜ LẬT: 0.40 GIÂY"})
        val wait=SeekBar(this).apply{max=185;progress=25};root.addView(wait);wait.setOnSeekBarChangeListener(listener{DragonRunner.waitSeconds=.15+it*.01})
        root.addView(TextView(this).apply{text="DELAY CLICK: 0.10 GIÂY"})
        val delay=SeekBar(this).apply{max=149;progress=9};root.addView(delay);delay.setOnSeekBarChangeListener(listener{DragonRunner.delaySeconds=.01+it*.01})
        val loop=CheckBox(this).apply{text="Tự lặp vòng";isChecked=true};root.addView(loop);loop.setOnCheckedChangeListener{_,v->DragonRunner.autoLoop=v}
        root.addView(space())
        fun button(text:String,action:()->Unit){root.addView(Button(this).apply{this.text=text;setOnClickListener{action()}})}
        button("1 · Cấp quyền overlay nổi"){if(!Settings.canDrawOverlays(this))startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))}
        button("2 · Bật quyền Accessibility / Click"){startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))}
        button("3 · Cấp quyền chụp màn hình & khởi chạy"){startCapture()}
        button("Mở bảng điều khiển nổi"){if(Settings.canDrawOverlays(this))startService(Intent(this,OverlayService::class.java)) else Toast.makeText(this,"Hãy cấp quyền overlay trước",Toast.LENGTH_LONG).show()}
        button("Dừng xử lý / Reset"){DragonRunner.reset();stopService(Intent(this,OverlayService::class.java));stopService(Intent(this,CaptureService::class.java))}
        root.addView(TextView(this).apply{text="Lưu ý: Chọn chế độ, cấp đủ 3 quyền rồi mở game. Tọa độ nhận diện hiện tính theo toàn màn hình; ROI tuỳ chỉnh sẽ được bổ sung ở bản tiếp theo.";textSize=12f;setPadding(4,16,4,0)})
        setContentView(ScrollView(this).apply{addView(root)})
    }
    private fun startCapture(){val mgr=getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager;startActivityForResult(mgr.createScreenCaptureIntent(),captureRequest)}
    @Deprecated("Activity result API kept for broad Android compatibility")
    override fun onActivityResult(requestCode:Int,resultCode:Int,data:Intent?){super.onActivityResult(requestCode,resultCode,data);if(requestCode==captureRequest&&resultCode==RESULT_OK&&data!=null){val i=Intent(this,CaptureService::class.java).putExtra("resultCode",resultCode).putExtra("data",data);if(Build.VERSION.SDK_INT>=26)startForegroundService(i) else startService(i);if(Settings.canDrawOverlays(this))startService(Intent(this,OverlayService::class.java));Toast.makeText(this,"Đã bật chụp màn hình. Mở bảng nổi để chạy.",Toast.LENGTH_LONG).show()}}
    private fun space()=TextView(this).apply{height=12}
    private fun listener(f:(Int)->Unit)=object:SeekBar.OnSeekBarChangeListener{override fun onProgressChanged(s:SeekBar?,p:Int,u:Boolean)=f(p);override fun onStartTrackingTouch(s:SeekBar?){};override fun onStopTrackingTouch(s:SeekBar?){}}
}
