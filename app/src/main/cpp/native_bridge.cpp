#include <jni.h>
#include <string>
#include <mutex>
#include <vector>
#include "tinyasr.h"
static tinyasr_models* m=nullptr; static tinyasr_session* s=nullptr; static tinyasr_file* f=nullptr; static std::mutex mu;
static std::string js(JNIEnv* e,jstring x){if(!x)return {};const char*p=e->GetStringUTFChars(x,nullptr);std::string r=p?p:"";if(p)e->ReleaseStringUTFChars(x,p);return r;}
static jstring ret(JNIEnv*e,const char*x){return e->NewStringUTF(x?x:"[]");}
extern "C" JNIEXPORT jstring JNICALL Java_com_farsinevis_app_NativeBridge_nativeInit(JNIEnv*e,jobject,jstring a,jstring v){std::lock_guard<std::mutex>g(mu);if(s){tinyasr_session_free(s);s=nullptr;}if(f){tinyasr_file_free(f);f=nullptr;}if(m){tinyasr_free(m);m=nullptr;}auto aa=js(e,a),vv=js(e,v);char err[512]={};m=tinyasr_load_file(aa.c_str(),vv.c_str(),err,sizeof err);return ret(e,m?"":err);}
extern "C" JNIEXPORT jstring JNICALL Java_com_farsinevis_app_NativeBridge_nativeStartLive(JNIEnv*e,jobject){std::lock_guard<std::mutex>g(mu);char err[512]={};s=tinyasr_session_new(m,"fa",nullptr,2,1,err,sizeof err);return ret(e,s?"":err);}
extern "C" JNIEXPORT jstring JNICALL Java_com_farsinevis_app_NativeBridge_nativePushLive(JNIEnv*e,jobject,jfloatArray a){std::lock_guard<std::mutex>g(mu);if(!s||!a)return ret(e,"[]");jsize n=e->GetArrayLength(a);std::vector<float>x(n);e->GetFloatArrayRegion(a,0,n,x.data());return ret(e,tinyasr_session_push(s,x.data(),x.size()));}
extern "C" JNIEXPORT jstring JNICALL Java_com_farsinevis_app_NativeBridge_nativeFinishLive(JNIEnv*e,jobject){std::lock_guard<std::mutex>g(mu);if(!s)return ret(e,"[]");auto r=ret(e,tinyasr_session_finish(s));tinyasr_session_free(s);s=nullptr;return r;}
extern "C" JNIEXPORT jstring JNICALL Java_com_farsinevis_app_NativeBridge_nativeStartFile(JNIEnv*e,jobject){std::lock_guard<std::mutex>g(mu);char err[512]={};f=tinyasr_file_new(m,"fa",2,err,sizeof err);return ret(e,f?"":err);}
extern "C" JNIEXPORT void JNICALL Java_com_farsinevis_app_NativeBridge_nativePushFile(JNIEnv*e,jobject,jfloatArray a){std::lock_guard<std::mutex>g(mu);if(!f||!a)return;jsize n=e->GetArrayLength(a);std::vector<float>x(n);e->GetFloatArrayRegion(a,0,n,x.data());tinyasr_file_push(f,x.data(),x.size());}
extern "C" JNIEXPORT jstring JNICALL Java_com_farsinevis_app_NativeBridge_nativeFinishFile(JNIEnv*e,jobject){std::lock_guard<std::mutex>g(mu);if(!f)return ret(e,"[]");tinyasr_file_finish(f);std::string r="[";bool first=true;const char*p;while((p=tinyasr_file_next(f))){std::string q(p);if(q.size()>1&&q.front()=='['&&q.back()==']')q=q.substr(1,q.size()-2);if(q.empty())continue;if(!first)r+=",";r+=q;first=false;}r+="]";tinyasr_file_free(f);f=nullptr;return ret(e,r.c_str());}
extern "C" JNIEXPORT void JNICALL Java_com_farsinevis_app_NativeBridge_nativeRelease(JNIEnv*,jobject){std::lock_guard<std::mutex>g(mu);if(s)tinyasr_session_free(s);if(f)tinyasr_file_free(f);if(m)tinyasr_free(m);s=nullptr;f=nullptr;m=nullptr;}