package com.farsinevis.app
object NativeBridge {
 init { System.loadLibrary("farsinevis_jni") }
 external fun nativeInit(asrPath:String, vadPath:String):String
 external fun nativeStartLive():String
 external fun nativePushLive(pcm:FloatArray):String
 external fun nativeFinishLive():String
 external fun nativeStartFile():String
 external fun nativePushFile(pcm:FloatArray)
 external fun nativeFinishFile():String
 external fun nativeRelease()
}