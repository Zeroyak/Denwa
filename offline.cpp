#include <jni.h>
#include <chrono>
#include <string>

#include "ctranslate2/translator.h"
#include "sentencepiece_processor.h"
using namespace std;
struct Translate {
 sentencepiece::SentencePieceProcessor p,target;
 ctranslate2::Translator t;
 Translate(string dir):t(dir+"/model",ctranslate2::Device::CPU,ctranslate2::ComputeType::INT8){
  if(!p.Load(dir+"/source.spm").ok()||!target.Load(dir+"/target.spm").ok()) throw runtime_error("SentencePiece");
 }
 string run(const string& text){
  vector<string> v; p.Encode(text,&v);
  if(v.empty())return "";
  v.push_back("</s>");
  ctranslate2::TranslationOptions opts;opts.beam_size=2;opts.max_decoding_length=56;opts.no_repeat_ngram_size=3;
  auto r=t.translate_batch({v},opts);
  string out;target.Decode(r.at(0).hypotheses.at(0),&out);return out;
 }
};

static Translate *ru;
#define JNI(name) extern "C" JNIEXPORT jstring JNICALL Java_jp_denwa_miccheck_Engine_##name
#define FAIL catch(const exception &e){j->ThrowNew(j->FindClass("java/lang/IllegalStateException"),e.what());return nullptr;}
JNI(init)(JNIEnv *j,jclass,jstring path)try{
 const char *s=j->GetStringUTFChars(path,nullptr);string dir=s;j->ReleaseStringUTFChars(path,s);
 if(!ru)ru=new Translate(dir+"/ja_ru");
 return j->NewStringUTF("ok");
}FAIL
JNI(translate)(JNIEnv *j,jclass,jstring text)try{
 const char *s=j->GetStringUTFChars(text,nullptr);string src=s;j->ReleaseStringUTFChars(text,s);
 return j->NewStringUTF(ru->run(src).c_str());
}FAIL
