package com.milo.core

/** Ignore long transcripts that closely repeat Milo's own very recent speech. */
class SpeechEchoGuard {
 private val spoken=ArrayDeque<Pair<List<String>,Long>>()
 private fun tokens(text:String)=text.lowercase().replace(Regex("[^a-z ]")," ").split(Regex("\\s+")).filter{it.isNotBlank()}
 fun remember(text:String,now:Long){spoken.addLast(tokens(text) to now);while(spoken.size>10)spoken.removeFirst()}
 fun finished(now:Long){if(spoken.isNotEmpty()){val last=spoken.removeLast();spoken.addLast(last.first to now)}}
 fun matches(text:String,now:Long):Boolean {
  if(VideoDemoSession.stopRequest(ProductionPresence.address(text)))return false
  val words=tokens(text);if(words.size<4)return false
  return spoken.any{(own,time)->
   if(now-time !in 0..6000L||own.size<4)return@any false
   // Compare ordered spans, not just common words from an unrelated sentence.
   own.windowed(minOf(words.size,own.size)).any{span->
    val shared=words.count{it in span}
    shared>=4&&shared.toFloat()/maxOf(words.size,span.size)>=.85f
   }
  }
 }
}
