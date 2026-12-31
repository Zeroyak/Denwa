#include "llama.h"
#include <jni.h>
#include <atomic>
static std::atomic<int> epoch{0};
#include <chrono>
#include <string>
#include <vector>
#include <cstdio>
using namespace std;
static llama_model *model;
static llama_context *ctx;
static const llama_vocab *vocab;
static void quiet(ggml_log_level,const char*,void*){}
static bool loadModel(const char *path){
 if(ctx)return true;
 llama_log_set(quiet,nullptr);
 llama_backend_init();
 auto p=llama_model_default_params();p.n_gpu_layers=0;
 model=llama_model_load_from_file(path,p);
 if(!model)return false;
 vocab=llama_model_get_vocab(model);
 auto c=llama_context_default_params();c.n_ctx=512;c.n_batch=256;c.n_ubatch=256;
 c.n_threads=c.n_threads_batch=3;
 ctx=llama_init_from_model(model,c);
 return ctx!=nullptr;
}
static string translateHY(string ja,int ticket=0){
 if(!ctx||ja.empty())return "";
 auto begin=chrono::steady_clock::now();
 string prompt="<｜hy_begin▁of▁sentence｜><｜hy_User｜>Translate into Russian only.\n\n"+ja+"<｜hy_Assistant｜>";
 vector<llama_token> tokens(250);
 int n=llama_tokenize(vocab,prompt.data(),prompt.size(),tokens.data(),tokens.size(),false,true);
 if(n<=0)return "";
 // Reuse only an identical static instruction, never speech from a previous request.
 static vector<llama_token> prefix;
 auto memory=llama_get_memory(ctx);
 int skip=0;
 if(!prefix.empty()&&n>(int)prefix.size()&&std::equal(prefix.begin(),prefix.end(),tokens.begin())
    &&llama_memory_seq_rm(memory,0,prefix.size(),-1))skip=prefix.size();
 if(!skip){llama_memory_clear(memory,false);prefix.clear();}
 if(llama_decode(ctx,llama_batch_get_one(tokens.data()+skip,n-skip))){prefix.clear();return "";}
 if(prefix.empty()&&n>6)prefix.assign(tokens.begin(),tokens.begin()+6);
 auto sampler=llama_sampler_init_greedy();
 string out;bool complete=false;
 for(int i=0;i<70;i++){
  if(ticket!=epoch.load())break;
  auto token=llama_sampler_sample(sampler,ctx,-1);
  if(llama_vocab_is_eog(vocab,token)){complete=true;break;}
  char piece[512];int len=llama_token_to_piece(vocab,token,piece,sizeof piece,0,false);
  if(len<0)break;
  out.append(piece,len);
  if(chrono::steady_clock::now()-begin>chrono::seconds(6))break;
  if(llama_decode(ctx,llama_batch_get_one(&token,1)))break;
 }
 llama_sampler_free(sampler);
 return complete?out:"";
}
extern "C" JNIEXPORT jboolean JNICALL Java_jp_denwa_miccheck_Refine_init(JNIEnv *j,jclass,jstring path){
 const char *s=j->GetStringUTFChars(path,nullptr);bool ok=false;
 try{ok=loadModel(s);}catch(...){}
 j->ReleaseStringUTFChars(path,s);return ok;
}
extern "C" JNIEXPORT jint JNICALL Java_jp_denwa_miccheck_Refine_bump(JNIEnv*,jclass){
 return ++epoch;
}
extern "C" JNIEXPORT jbyteArray JNICALL Java_jp_denwa_miccheck_Refine_decode(JNIEnv *j,jclass,jbyteArray input,jint ticket){
 string ja(j->GetArrayLength(input),0),out;
 j->GetByteArrayRegion(input,0,ja.size(),(jbyte*)ja.data());
 try{if(epoch.load()==ticket)out=translateHY(ja,ticket);}catch(...){}
 auto result=j->NewByteArray(out.size());if(result)j->SetByteArrayRegion(result,0,out.size(),(const jbyte*)out.data());return result;
}
