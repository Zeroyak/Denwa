#include <jni.h>
#include <string>
#include <vector>
#include "tinyasr.h"
static tinyasr_models *models;
static jstring fail(JNIEnv* j,const char* reason){
 j->ThrowNew(j->FindClass("java/lang/IllegalStateException"),reason);
 return nullptr;
}
extern "C" JNIEXPORT jstring JNICALL Java_jp_denwa_miccheck_Engine_tiny(JNIEnv* j,jclass,jstring path,jshortArray input,jstring hint){
 char err[512]={};
 if(!models){
  const char* dir=j->GetStringUTFChars(path,nullptr);
  std::string root(dir);j->ReleaseStringUTFChars(path,dir);
  models=tinyasr_load_file((root+"/ja.tzf").c_str(),(root+"/silero.onnx").c_str(),err,sizeof err);
  if(!models)return fail(j,err);
  tinyasr_set_threads(models,3);
 }
 if(!input)return j->NewStringUTF("ready");
 auto f=tinyasr_file_new(models,"ja",4,err,sizeof err);
 if(!f)return fail(j,err);
 if(hint){
  const char *s=j->GetStringUTFChars(hint,nullptr);
  tinyasr_file_set_context(f,nullptr,nullptr,s,0.65f);
  j->ReleaseStringUTFChars(hint,s);
 }
 int n=j->GetArrayLength(input);
 std::vector<short> data(n);
 j->GetShortArrayRegion(input,0,n,data.data());
 std::vector<float> samples(n+3200);
 for(int i=0;i<n;i++)samples[i]=data[i]/32768.f;
 std::string out="[";
 auto drain=[&](){
  while(auto s=tinyasr_file_next(f)){if(out.size()>1)out+=",";out+=s;}
 };
 tinyasr_file_push(f,samples.data(),samples.size());drain();
 tinyasr_file_finish(f);drain();tinyasr_file_free(f);
 out+="]";
 return j->NewStringUTF(out.c_str());
}

// The recognizer lane supplies only new PCM since the preceding push.
static tinyasr_session *live;
extern "C" JNIEXPORT jstring JNICALL Java_jp_denwa_miccheck_Engine_stream(JNIEnv* j,jclass,jshortArray input,jint offset,jboolean last,jstring context){
 if(!input){tinyasr_session_free(live);live=nullptr;return nullptr;}
 if(!offset){
  tinyasr_session_free(live);
  char err[512]={};
  live=tinyasr_session_new(models,"ja",nullptr,4,0,err,sizeof err);
  if(!live)return fail(j,err);
  const char *s=j->GetStringUTFChars(context,nullptr);
  tinyasr_session_set_context(live,nullptr,nullptr,s,0.65f);
  j->ReleaseStringUTFChars(context,s);
 }
 if(!live)return fail(j,"TinyASR session closed");
 int n=j->GetArrayLength(input)-offset;
 if(n<0)return fail(j,"TinyASR offset");
 std::vector<short> pcm(n);
 if(n)j->GetShortArrayRegion(input,offset,n,pcm.data());
 std::vector<float> samples(n);
 for(int i=0;i<n;i++)samples[i]=pcm[i]/32768.f;
 std::string out="[";
 for(int i=0;i<n;i+=800){
  auto json=tinyasr_session_push(live,samples.data()+i,std::min(800,n-i));
  if(json&&*json){if(out.size()>1)out+=",";out+=json;}
 }
 if(last){
  auto json=tinyasr_session_finish(live);
  if(json&&*json){if(out.size()>1)out+=",";out+=json;}
  tinyasr_session_free(live);live=nullptr;
 }
 out+="]";
 return j->NewStringUTF(out.c_str());
}

extern "C" void* denwa_gate_create();
extern "C" void denwa_gate_drop(void*);
extern "C" float denwa_gate_push(const tinyasr_models*,void*,const int16_t*);
extern "C" JNIEXPORT jlong JNICALL Java_jp_denwa_miccheck_Engine_newGate(JNIEnv*,jclass){
 return reinterpret_cast<jlong>(denwa_gate_create());
}
extern "C" JNIEXPORT void JNICALL Java_jp_denwa_miccheck_Engine_freeGate(JNIEnv*,jclass,jlong h){
 denwa_gate_drop(reinterpret_cast<void*>(h));
}
extern "C" JNIEXPORT jfloat JNICALL Java_jp_denwa_miccheck_Engine_probability(JNIEnv* j,jclass,jlong h,jshortArray frame){
 if(!frame||j->GetArrayLength(frame)!=800)return -1;
 jshort pcm[800];j->GetShortArrayRegion(frame,0,800,pcm);
 return denwa_gate_push(models,reinterpret_cast<void*>(h),pcm);
}
