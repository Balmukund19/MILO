#include <jni.h>
#include <android/log.h>
#include <atomic>
#include <mutex>
#include <string>
#include <vector>
#include "llama.h"

static std::mutex gate;
static std::atomic_bool cancelled(false);
static llama_model * model = nullptr;
static llama_context * context = nullptr;
static const llama_vocab * vocab = nullptr;
static bool abort_cb(void *) { return cancelled.load(); }
static std::string utf(JNIEnv *env, jstring text) { const char *p=env->GetStringUTFChars(text,nullptr); std::string s(p); env->ReleaseStringUTFChars(text,p); return s; }
static jstring fail(JNIEnv *env, const char *message) { return env->NewStringUTF(message); }

extern "C" JNIEXPORT jboolean JNICALL Java_com_milo_robot_LocalLlm_nativeLoad(JNIEnv *env,jobject,jstring filename,jint threads) {
  std::lock_guard<std::mutex> lock(gate); cancelled=false;
  if(context) { llama_free(context); context=nullptr; }
  if(model) { llama_model_free(model); model=nullptr; }
  llama_model_params mp=llama_model_default_params(); mp.n_gpu_layers=0;
  model=llama_model_load_from_file(utf(env,filename).c_str(),mp); if(!model) return JNI_FALSE;
  vocab=llama_model_get_vocab(model); llama_context_params cp=llama_context_default_params();
  cp.n_ctx=2048; cp.n_batch=512; cp.n_threads=threads; cp.n_threads_batch=threads; cp.abort_callback=abort_cb;
  context=llama_init_from_model(model,cp); return context?JNI_TRUE:JNI_FALSE;
}
extern "C" JNIEXPORT jstring JNICALL Java_com_milo_robot_LocalLlm_nativeGenerate(JNIEnv *env,jobject,jstring prompt,jint maximum) {
  std::lock_guard<std::mutex> lock(gate); if(!context||!vocab) return fail(env,"ERROR: model is not loaded"); cancelled=false;
  std::string input=utf(env,prompt); std::vector<llama_token> tokens(input.size()+8);
  int count=llama_tokenize(vocab,input.c_str(),(int)input.size(),tokens.data(),(int)tokens.size(),true,true);
  if(count<0) return fail(env,"ERROR: prompt tokenization failed"); tokens.resize(count);
  if((int)tokens.size()>=2048) return fail(env,"ERROR: prompt is too long");
  llama_memory_clear(llama_get_memory(context),true);
  if(llama_decode(context,llama_batch_get_one(tokens.data(),(int)tokens.size()))!=0) return fail(env,"ERROR: prompt decoding failed");
  auto chain=llama_sampler_chain_init(llama_sampler_chain_default_params());
  llama_sampler_chain_add(chain,llama_sampler_init_top_k(40)); llama_sampler_chain_add(chain,llama_sampler_init_top_p(0.9f,1));
  llama_sampler_chain_add(chain,llama_sampler_init_temp(0.55f)); llama_sampler_chain_add(chain,llama_sampler_init_dist(0));
  std::string output; for(int i=0;i<maximum&&!cancelled;i++) { llama_token token=llama_sampler_sample(chain,context,-1); if(llama_vocab_is_eog(vocab,token)) break;
    char piece[256]; int n=llama_token_to_piece(vocab,token,piece,sizeof(piece),0,true); if(n>0) output.append(piece,n);
    if(llama_decode(context,llama_batch_get_one(&token,1))!=0) break; }
  llama_sampler_free(chain); if(cancelled) return fail(env,"ERROR: cancelled"); return env->NewStringUTF(output.c_str());
}
extern "C" JNIEXPORT void JNICALL Java_com_milo_robot_LocalLlm_nativeCancel(JNIEnv *,jobject) { cancelled=true; }
