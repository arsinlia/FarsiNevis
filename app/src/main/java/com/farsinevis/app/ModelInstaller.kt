package com.farsinevis.app
import android.content.Context
import java.io.File
import java.net.URL
import java.util.zip.GZIPInputStream
object ModelInstaller {
 private const val BASE="https://huggingface.co/TelegramMessenger/TinyASR/resolve/main/models/"
 data class PairFiles(val asr:File,val vad:File)
 fun install(c:Context):PairFiles {
  val d=File(c.filesDir,"models").apply{mkdirs()}
  val a=File(d,"fa.tzf"); val v=File(d,"silero_vad.onnx")
  if(!a.exists()||a.length()==0L) download(BASE+"fa.tzf.gz",a)
  if(!v.exists()||v.length()==0L) download(BASE+"silero_vad.onnx.gz",v)
  return PairFiles(a,v)
 }
 private fun download(url:String,dest:File) {
  val tmp=File(dest.parentFile,dest.name+".part")
  URL(url).openConnection().apply{connectTimeout=20000;readTimeout=60000}.getInputStream().use{raw->
   GZIPInputStream(raw).use{input->tmp.outputStream().use{input.copyTo(it)}}
  }
  if(!tmp.renameTo(dest)){tmp.copyTo(dest,true);tmp.delete()}
 }
}