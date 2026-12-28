package com.farsinevis.app
import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.*
import org.json.JSONArray
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.concurrent.thread
class MainActivity:Activity(){
 private lateinit var status:TextView; private lateinit var result:TextView; private lateinit var record:Button
 private val active=AtomicBoolean(false); private var audio:AudioRecord?=null; private var ready=false; private val pick=10
 override fun onCreate(b:Bundle?){super.onCreate(b);buildUi();if(checkSelfPermission(Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED)requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO),11);status.text="در حال دریافت مدل فارسی...";thread{try{val p=ModelInstaller.install(this);val e=NativeBridge.nativeInit(p.asr.absolutePath,p.vad.absolutePath);runOnUiThread{ready=e.isBlank();status.text=if(ready)"مدل آماده است؛ پردازش روی گوشی انجام می‌شود" else "خطای مدل: $e"}}catch(e:Exception){runOnUiThread{status.text="خطا: ${e.message}"}}}}
 private fun buildUi(){val root=LinearLayout(this).apply{orientation=1;layoutDirection=View.LAYOUT_DIRECTION_RTL;setPadding(24,32,24,24)};root.addView(TextView(this).apply{text="فارسی‌نویس";textSize=28f;gravity=Gravity.CENTER});status=TextView(this).apply{gravity=Gravity.CENTER;setPadding(0,16,0,16)};root.addView(status);record=Button(this).apply{text="شروع ضبط زنده";setOnClickListener{if(active.get())stopLive()else startLive()}};root.addView(record);root.addView(Button(this).apply{text="انتخاب فایل WAV";setOnClickListener{pickFile()}});root.addView(Button(this).apply{text="تاریخچه";setOnClickListener{result.text=getPreferences(0).getString("history","تاریخچه خالی است")}});root.addView(Button(this).apply{text="کپی متن";setOnClickListener{val c=getSystemService(CLIPBOARD_SERVICE) as android.content.ClipboardManager;c.setPrimaryClip(android.content.ClipData.newPlainText("فارسی‌نویس",result.text));toast("کپی شد")}});root.addView(Button(this).apply{text="اشتراک‌گذاری";setOnClickListener{startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply{type="text/plain";putExtra(Intent.EXTRA_TEXT,result.text.toString())},"اشتراک‌گذاری"))}});result=TextView(this).apply{text="متن تشخیص داده‌شده اینجا نمایش داده می‌شود";textSize=18f;setPadding(8,20,8,20)};root.addView(ScrollView(this).apply{addView(result)},LinearLayout.LayoutParams(-1,0,1f));setContentView(root)}
 private fun startLive(){if(!ready){toast("مدل هنوز آماده نیست");return};if(checkSelfPermission(Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED){requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO),11);return};val e=NativeBridge.nativeStartLive();if(e.isNotBlank()){toast(e);return};val min=AudioRecord.getMinBufferSize(16000,AudioFormat.CHANNEL_IN_MONO,AudioFormat.ENCODING_PCM_16BIT);val a=AudioRecord(MediaRecorder.AudioSource.MIC,16000,AudioFormat.CHANNEL_IN_MONO,AudioFormat.ENCODING_PCM_16BIT,maxOf(min,4096));if(a.state!=AudioRecord.STATE_INITIALIZED){toast("میکروفون آماده نشد");return};audio=a;active.set(true);record.text="توقف";a.startRecording();thread{val b=ShortArray(2048);while(active.get()){val n=a.read(b,0,b.size);if(n>0){val f=FloatArray(n){b[it]/32768f};val t=eventText(NativeBridge.nativePushLive(f));if(t.isNotBlank())runOnUiThread{result.text=t}}}}}
 private fun stopLive(){active.set(false);try{audio?.stop();audio?.release()}catch(_:Exception){};audio=null;val t=eventText(NativeBridge.nativeFinishLive());if(t.isNotBlank())result.text=t;saveHistory(result.text.toString());record.text="شروع ضبط زنده";status.text="ضبط پایان یافت"}
 private fun pickFile(){if(!ready){toast("مدل آماده نیست");return};startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).apply{addCategory(Intent.CATEGORY_OPENABLE);type="audio/wav"},pick)}
 @Deprecated("legacy") override fun onActivityResult(r:Int,c:Int,d:Intent?){super.onActivityResult(r,c,d);if(r!=pick||c!=RESULT_OK)return;val u:Uri=d?.data?:return;thread{try{val pcm=contentResolver.openInputStream(u)!!.use{readWav(it.readBytes())};val e=NativeBridge.nativeStartFile();if(e.isNotBlank())throw Exception(e);var i=0;while(i<pcm.size){val j=minOf(i+128000,pcm.size);NativeBridge.nativePushFile(pcm.copyOfRange(i,j));i=j};val t=fileText(NativeBridge.nativeFinishFile());runOnUiThread{result.text=t;saveHistory(t);status.text="تبدیل فایل پایان یافت"}}catch(e:Exception){runOnUiThread{status.text="خطای فایل: ${e.message}"}}}}
 private fun readWav(x:ByteArray):FloatArray{require(x.size>44&&String(x,0,4)=="RIFF"&&String(x,8,4)=="WAVE");val b=ByteBuffer.wrap(x).order(ByteOrder.LITTLE_ENDIAN);var p=12;var ch=0;var rate=0;var bits=0;var off=-1;var size=0;while(p+8<=x.size){val id=String(x,p,4);val n=b.getInt(p+4).coerceAtLeast(0);val st=p+8;if(id=="fmt "&&n>=16){require(b.getShort(st).toInt()==1);ch=b.getShort(st+2).toInt();rate=b.getInt(st+4);bits=b.getShort(st+14).toInt()}else if(id=="data"){off=st;size=minOf(n,x.size-st);break};p=st+n+(n and 1)};require(ch>0&&rate>0&&bits==16&&off>=0);val frames=size/(2*ch);val mono=FloatArray(frames){i->var s=0f;for(k in 0 until ch)s+=b.getShort(off+(i*ch+k)*2)/32768f;s/ch};if(rate==16000)return mono;val count=(frames.toLong()*16000/rate).toInt();return FloatArray(count){i->val z=i.toDouble()*rate/16000;val l=z.toInt().coerceIn(0,frames-1);val h=(l+1).coerceAtMost(frames-1);val q=(z-l).toFloat();mono[l]*(1-q)+mono[h]*q}}
 private fun eventText(s:String)=try{val a=JSONArray(s);val w=mutableListOf<String>();for(i in 0 until a.length()){val o=a.optJSONObject(i)?:continue;val l=when(o.optString("type")){"commit"->o.optJSONArray("words");"partial"->o.optJSONArray("open");"replace"->o.optJSONArray("words");else->null}?:continue;for(j in 0 until l.length())l.optJSONObject(j)?.optString("text")?.takeIf{it.isNotBlank()}?.let{w.add(it)}};w.joinToString(" ")}catch(_:Exception){""}
 private fun fileText(s:String)=try{val a=JSONArray(s);(0 until a.length()).mapNotNull{a.optJSONObject(it)?.optString("text")?.takeIf{t->t.isNotBlank()}}.joinToString(" ")}catch(_:Exception){s}
 private fun saveHistory(t:String){if(t.isBlank())return;val old=getPreferences(0).getString("history","")?: "";getPreferences(0).edit().putString("history",(t+"

"+old).take(12000)).apply()}
 private fun toast(s:String)=Toast.makeText(this,s,Toast.LENGTH_SHORT).show()
 override fun onDestroy(){active.set(false);try{audio?.stop();audio?.release()}catch(_:Exception){};NativeBridge.nativeRelease();super.onDestroy()}
}