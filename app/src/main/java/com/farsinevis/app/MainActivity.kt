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
 private lateinit var status:TextView; private lateinit var result:EditText; private lateinit var record:Button; private lateinit var menuButton:Button; private var settingsOpen=false
 private val active=AtomicBoolean(false); private val liveLock=Any(); private var liveCommitted=""; private var livePartial=""; private var liveGeneration=0L; private var audio:AudioRecord?=null; private var ready=false; private val pick=10
 override fun onCreate(b:Bundle?){super.onCreate(b);buildUi();if(checkSelfPermission(Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED)requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO),11);status.text="در حال دریافت مدل فارسی...";thread{try{val p=ModelInstaller.install(this);val e=NativeBridge.nativeInit(p.asr.absolutePath,p.vad.absolutePath);runOnUiThread{ready=e.isBlank();status.text=if(ready)"مدل آماده است؛ پردازش روی گوشی انجام می‌شود" else "خطای مدل: $e"}}catch(e:Exception){runOnUiThread{status.text="خطا: ${e.message}"}}}}
 private fun buildUi(){
  val previousText=if(this::result.isInitialized)result.text.toString() else ""
  val previousStatus=if(this::status.isInitialized)status.text.toString() else "در حال آماده‌سازی مدل فارسی..."
  settingsOpen=false
  val root=LinearLayout(this).apply{orientation=1;layoutDirection=View.LAYOUT_DIRECTION_RTL;setPadding(dp(18),dp(18),dp(18),dp(16));setBackgroundColor(pageColor())}
  val toolbar=LinearLayout(this).apply{orientation=0;gravity=Gravity.CENTER_VERTICAL;layoutDirection=View.LAYOUT_DIRECTION_RTL}
  menuButton=Button(this).apply{text="☰";textSize=22f;minWidth=dp(52);setPadding(0,0,0,0);background=rounded(accentColor(),dp(14));setTextColor(-1);setOnClickListener{showAppMenu(this)}}
  toolbar.addView(menuButton,LinearLayout.LayoutParams(dp(54),dp(48)))
  toolbar.addView(TextView(this).apply{text="فارسی‌نویس";textSize=25f;setTextColor(primaryText());gravity=Gravity.CENTER_VERTICAL;setPadding(dp(12),0,0,0);typeface=android.graphics.Typeface.DEFAULT_BOLD},LinearLayout.LayoutParams(0,dp(52),1f))
  root.addView(toolbar)
  status=TextView(this).apply{text=previousStatus;textSize=13f;gravity=Gravity.CENTER;setTextColor(secondaryText());setPadding(0,dp(10),0,dp(12))}
  root.addView(status)
  record=Button(this).apply{text="🎙  گفتار به متن جدید";textSize=16f;isAllCaps=false;setTextColor(-1);background=rounded(accentColor(),dp(18));setOnClickListener{if(active.get())stopLive()else startLive()}}
  root.addView(record,LinearLayout.LayoutParams(-1,dp(58)).apply{bottomMargin=dp(10)})
  root.addView(Button(this).apply{text="♫  انتخاب فایل صوتی";textSize=16f;isAllCaps=false;setTextColor(accentColor());background=rounded(surfaceColor(),dp(18));setOnClickListener{pickFile()}},LinearLayout.LayoutParams(-1,dp(56)).apply{bottomMargin=dp(16)})
  result=EditText(this).apply{hint="متن تبدیل‌شده در این قسمت نوشته می‌شود...";textSize=textSizePref();gravity=Gravity.TOP or Gravity.START;setTextColor(primaryText());setHintTextColor(secondaryText());setPadding(dp(16),dp(16),dp(16),dp(16));background=rounded(surfaceColor(),dp(18));minLines=8;setTextIsSelectable(true)}
  result.setText(previousText)
  root.addView(ScrollView(this).apply{isFillViewport=true;addView(result,android.view.ViewGroup.LayoutParams(-1,-1))},LinearLayout.LayoutParams(-1,0,1f))
  setContentView(root)
 }
 private fun showAppMenu(anchor:View){val p=PopupMenu(this,anchor,Gravity.END);listOf("صفحه اصلی","تنظیمات","تاریخچه","کپی متن","اشتراک‌گذاری","راهنما","بازیابی تاریخچه از کلیپ‌بورد").forEachIndexed{i,s->p.menu.add(0,i,i,s)};p.setOnMenuItemClickListener{item->when(item.itemId){0->buildUi();1->showSettings();2->showHistory();3->copyText();4->shareText();5->showHelp();6->restoreHistoryFromClipboard()};true};p.show()}
 private fun showSettings(){settingsOpen=true;val root=LinearLayout(this).apply{orientation=1;layoutDirection=View.LAYOUT_DIRECTION_RTL;setPadding(dp(18),dp(18),dp(18),dp(18));setBackgroundColor(pageColor())}
  val top=LinearLayout(this).apply{orientation=0;gravity=Gravity.CENTER_VERTICAL;layoutDirection=View.LAYOUT_DIRECTION_RTL}
  top.addView(Button(this).apply{text="‹";textSize=28f;isAllCaps=false;background=rounded(surfaceColor(),dp(12));setTextColor(accentColor());setOnClickListener{settingsOpen=false;buildUi()}},LinearLayout.LayoutParams(dp(52),dp(48)))
  top.addView(TextView(this).apply{text="تنظیمات";textSize=23f;typeface=android.graphics.Typeface.DEFAULT_BOLD;setTextColor(primaryText());setPadding(dp(12),0,0,0)},LinearLayout.LayoutParams(-1,dp(48)))
  root.addView(top);root.addView(sectionTitle("پوسته و ظاهر"))
  root.addView(TextView(this).apply{text="حالت نمایش";textSize=15f;setTextColor(primaryText());setPadding(0,dp(8),0,dp(6))})
  val modeRow=LinearLayout(this).apply{orientation=0;layoutDirection=View.LAYOUT_DIRECTION_RTL}
  listOf("سیستم" to "system","روشن" to "light","تاریک" to "dark").forEach{(label,value)->modeRow.addView(Button(this).apply{text=label;isAllCaps=false;textSize=14f;setTextColor(if(themeMode()==value)-1 else accentColor());background=rounded(if(themeMode()==value)accentColor() else surfaceColor(),dp(12));setOnClickListener{getPreferences(0).edit().putString("theme_mode",value).apply();showSettings()}},LinearLayout.LayoutParams(0,dp(48),1f).apply{marginEnd=dp(5)})}
  root.addView(modeRow)
  root.addView(TextView(this).apply{text="رنگ اصلی برنامه";textSize=15f;setTextColor(primaryText());setPadding(0,dp(18),0,dp(6))})
  val colors=listOf("آبی" to "blue","بنفش" to "purple","سبز" to "green","نارنجی" to "orange")
  val colorRow=LinearLayout(this).apply{orientation=0;layoutDirection=View.LAYOUT_DIRECTION_RTL}
  colors.forEach{(label,value)->colorRow.addView(Button(this).apply{text=label;isAllCaps=false;textSize=13f;setTextColor(-1);background=rounded(colorFor(value),dp(12));setOnClickListener{getPreferences(0).edit().putString("accent",value).apply();showSettings()}},LinearLayout.LayoutParams(0,dp(46),1f).apply{marginEnd=dp(5)})};root.addView(colorRow)
  root.addView(TextView(this).apply{text="اندازه نوشته‌ها";textSize=15f;setTextColor(primaryText());setPadding(0,dp(18),0,dp(4))})
  root.addView(SeekBar(this).apply{max=8;progress=(textSizePref().toInt()-14).coerceIn(0,8);setOnSeekBarChangeListener(object:SeekBar.OnSeekBarChangeListener{override fun onProgressChanged(s:SeekBar?,v:Int,u:Boolean){if(u)getPreferences(0).edit().putInt("text_size",14+v).apply()};override fun onStartTrackingTouch(s:SeekBar?){};override fun onStopTrackingTouch(s:SeekBar?){showSettings()}})})
  root.addView(sectionTitle("تنظیمات گفتار"));root.addView(TextView(this).apply{text="زبان تشخیص: فارسی\nپردازش گفتار پس از دریافت مدل، روی خود گوشی انجام می‌شود.";textSize=14f;setTextColor(secondaryText());setPadding(dp(12),dp(12),dp(12),dp(12));background=rounded(surfaceColor(),dp(12))})
  root.addView(sectionTitle("اطلاعات برنامه"));root.addView(TextView(this).apply{text="فارسی‌نویس\nنسخه ۰٫۲٫۰";textSize=14f;setTextColor(primaryText());setPadding(dp(12),dp(12),dp(12),dp(12))})
  setContentView(ScrollView(this).apply{addView(root)})
 }
 private fun restoreHistoryFromClipboard(){val c=getSystemService(CLIPBOARD_SERVICE) as android.content.ClipboardManager;val t=c.primaryClip?.getItemAt(0)?.coerceToText(this)?.toString().orEmpty();if(t.isBlank()){toast("متنی در کلیپ‌بورد وجود ندارد");return};getPreferences(0).edit().putString("history",t.take(12000)).apply();result.setText(t);status.text="تاریخچه بازیابی شد";toast("تاریخچه بازیابی شد")}
 private fun showHistory(){val old=getPreferences(0).getString("history","")?:"";result.setText(if(old.isBlank())"تاریخچه خالی است" else old);status.text="تاریخچه تبدیل‌ها"}
 private fun copyText(){val c=getSystemService(CLIPBOARD_SERVICE) as android.content.ClipboardManager;c.setPrimaryClip(android.content.ClipData.newPlainText("فارسی‌نویس",result.text));toast("متن کپی شد")}
 private fun shareText(){startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply{type="text/plain";putExtra(Intent.EXTRA_TEXT,result.text.toString())},"اشتراک‌گذاری متن"))}
 private fun showHelp(){android.app.AlertDialog.Builder(this).setTitle("راهنمای فارسی‌نویس").setMessage("برای تبدیل گفتار، گزینه «گفتار به متن جدید» را بزنید. متن در طول مکث‌ها حفظ می‌شود و با زدن توقف، جلسه پایان می‌یابد. برای واردکردن فایل، گزینه «انتخاب فایل صوتی» را انتخاب کنید. در نسخه فعلی فایل WAV با صدای PCM شانزده‌بیتی پشتیبانی می‌شود.").setPositiveButton("متوجه شدم",null).show()}
 private fun sectionTitle(s:String)=TextView(this).apply{text=s;textSize=18f;typeface=android.graphics.Typeface.DEFAULT_BOLD;setTextColor(accentColor());setPadding(0,dp(22),0,dp(8))}
 private fun themeMode()=getPreferences(0).getString("theme_mode","system")?:"system"
 private fun isDark():Boolean=when(themeMode()){"dark"->true;"light"->false;else->(resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK)==android.content.res.Configuration.UI_MODE_NIGHT_YES}
 private fun accentColor():Int=colorFor(getPreferences(0).getString("accent","blue")?:"blue")
 private fun colorFor(v:String):Int=when(v){"purple"->android.graphics.Color.rgb(105,75,210);"green"->android.graphics.Color.rgb(20,150,105);"orange"->android.graphics.Color.rgb(220,120,25);else->android.graphics.Color.rgb(20,105,220)}
 private fun pageColor()=if(isDark())android.graphics.Color.rgb(20,24,34) else android.graphics.Color.rgb(244,247,253)
 private fun surfaceColor()=if(isDark())android.graphics.Color.rgb(34,40,54) else android.graphics.Color.WHITE
 private fun primaryText()=if(isDark())android.graphics.Color.rgb(245,247,255) else android.graphics.Color.rgb(25,38,64)
 private fun secondaryText()=if(isDark())android.graphics.Color.rgb(175,186,205) else android.graphics.Color.rgb(93,108,132)
 private fun textSizePref()=getPreferences(0).getInt("text_size",18).toFloat()
 private fun dp(v:Int)= (v*resources.displayMetrics.density).toInt()
 private fun rounded(color:Int,r:Int)=android.graphics.drawable.GradientDrawable().apply{setColor(color);cornerRadius=r.toFloat()}
 private fun startLive(){if(!ready){this@MainActivity.toast("مدل هنوز آماده نیست");return};if(checkSelfPermission(Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED){requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO),11);return};val e=synchronized(liveLock){val error=NativeBridge.nativeStartLive();if(error.isBlank()){liveCommitted="";livePartial="";liveGeneration++};error};if(e.isNotBlank()){this@MainActivity.toast(e);return};val min=AudioRecord.getMinBufferSize(16000,AudioFormat.CHANNEL_IN_MONO,AudioFormat.ENCODING_PCM_16BIT);val a=AudioRecord(MediaRecorder.AudioSource.MIC,16000,AudioFormat.CHANNEL_IN_MONO,AudioFormat.ENCODING_PCM_16BIT,maxOf(min,4096));if(a.state!=AudioRecord.STATE_INITIALIZED){this@MainActivity.toast("میکروفون آماده نشد");return};audio=a;result.setText("");active.set(true);record.text="⏹  توقف گفتار";a.startRecording();val generation=synchronized(liveLock){liveGeneration};thread{val b=ShortArray(2048);while(active.get()){val n=a.read(b,0,b.size);if(n>0){val f=FloatArray(n){b[it]/32768f};val t=synchronized(liveLock){if(active.get()&&generation==liveGeneration)updateLiveText(NativeBridge.nativePushLive(f))else ""};if(t.isNotBlank())runOnUiThread{if(active.get()&&synchronized(liveLock){generation==liveGeneration})result.setText(t)}}}}}
 private fun stopLive(){active.set(false);try{audio?.stop();audio?.release()}catch(_:Exception){};audio=null;val t=synchronized(liveLock){liveGeneration++;updateLiveText(NativeBridge.nativeFinishLive())};val finalText=t.ifBlank{result.text.toString()};result.setText(finalText);saveHistory(finalText);record.text="🎙  گفتار به متن جدید";status.text="ضبط پایان یافت"}
 private fun pickFile(){if(!ready){this@MainActivity.toast("مدل آماده نیست");return};startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).apply{addCategory(Intent.CATEGORY_OPENABLE);type="audio/wav"},pick)}
 @Deprecated("legacy") override fun onActivityResult(r:Int,c:Int,d:Intent?){super.onActivityResult(r,c,d);if(r!=pick||c!=RESULT_OK)return;val u:Uri=d?.data?:return;thread{try{val pcm=contentResolver.openInputStream(u)!!.use{readWav(it.readBytes())};val e=NativeBridge.nativeStartFile();if(e.isNotBlank())throw Exception(e);var i=0;while(i<pcm.size){val j=minOf(i+128000,pcm.size);NativeBridge.nativePushFile(pcm.copyOfRange(i,j));i=j};val t=fileText(NativeBridge.nativeFinishFile());runOnUiThread{result.setText(t);saveHistory(t);status.text="تبدیل فایل پایان یافت"}}catch(e:Exception){runOnUiThread{status.text="خطای فایل: ${e.message}"}}}}
 private fun readWav(x:ByteArray):FloatArray{require(x.size>44&&String(x,0,4)=="RIFF"&&String(x,8,4)=="WAVE");val b=ByteBuffer.wrap(x).order(ByteOrder.LITTLE_ENDIAN);var p=12;var ch=0;var rate=0;var bits=0;var off=-1;var size=0;while(p+8<=x.size){val id=String(x,p,4);val n=b.getInt(p+4).coerceAtLeast(0);val st=p+8;if(id=="fmt "&&n>=16){require(b.getShort(st).toInt()==1);ch=b.getShort(st+2).toInt();rate=b.getInt(st+4);bits=b.getShort(st+14).toInt()}else if(id=="data"){off=st;size=minOf(n,x.size-st);break};p=st+n+(n and 1)};require(ch>0&&rate>0&&bits==16&&off>=0);val frames=size/(2*ch);val mono=FloatArray(frames){i->var s=0f;for(k in 0 until ch)s+=b.getShort(off+(i*ch+k)*2)/32768f;s/ch};if(rate==16000)return mono;val count=(frames.toLong()*16000/rate).toInt();return FloatArray(count){i->val z=i.toDouble()*rate/16000;val l=z.toInt().coerceIn(0,frames-1);val h=(l+1).coerceAtMost(frames-1);val q=(z-l).toFloat();mono[l]*(1-q)+mono[h]*q}}
 private fun updateLiveText(s:String):String{try{val a=JSONArray(s);fun words(l:JSONArray?):String{if(l==null)return "";val w=mutableListOf<String>();for(j in 0 until l.length())l.optJSONObject(j)?.optString("text")?.takeIf{it.isNotBlank()}?.let{w.add(it)};return w.joinToString(" ")};for(i in 0 until a.length()){val o=a.optJSONObject(i)?:continue;when(o.optString("type")){"commit"->{val t=words(o.optJSONArray("words"));if(t.isNotBlank())liveCommitted=listOf(liveCommitted,t).filter{it.isNotBlank()}.joinToString(" ")};"partial"->{val open=words(o.optJSONArray("open"));val tail=words(o.optJSONArray("tail"));livePartial=listOf(open,tail).filter{it.isNotBlank()}.joinToString(" ")};"replace"->{liveCommitted=words(o.optJSONArray("words"));livePartial=""}}}}catch(_:Exception){};return listOf(liveCommitted,livePartial).filter{it.isNotBlank()}.joinToString(" ")}
 private fun fileText(s:String)=try{val a=JSONArray(s);(0 until a.length()).mapNotNull{a.optJSONObject(it)?.optString("text")?.takeIf{t->t.isNotBlank()}}.joinToString(" ")}catch(_:Exception){s}
 private fun saveHistory(t:String){if(t.isBlank())return;val old=getPreferences(0).getString("history","")?: "";getPreferences(0).edit().putString("history",(t+"\n\n"+old).take(12000)).apply()}
 override fun onBackPressed(){if(settingsOpen){settingsOpen=false;buildUi()}else super.onBackPressed()}
 private fun toast(s:String)=Toast.makeText(this,s,Toast.LENGTH_SHORT).show()
 override fun onDestroy(){active.set(false);try{audio?.stop();audio?.release()}catch(_:Exception){};NativeBridge.nativeRelease();super.onDestroy()}
}