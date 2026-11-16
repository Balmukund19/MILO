package com.milo.robot

/** Deduplicates word-range callbacks and their fallback timers for a single utterance. */
internal class SpokenAffirmations(text:String) {
 data class Cue(val start:Int,val end:Int,val word:String,val precedingWords:Int)
 val cues=Regex("(?i)\\b(yes|yeah|yep|no|nope)\\b").findAll(text).map{m->Cue(m.range.first,m.range.last+1,m.value.lowercase(),text.take(m.range.first).trim().split(Regex("\\s+")).count{it.isNotBlank()})}.toList()
 private val fired=mutableSetOf<Int>()
 fun range(start:Int,end:Int):List<String> = cues.mapIndexedNotNull{i,c->if(start<c.end&&end>c.start&&fired.add(i))c.word else null}
 fun fallback(index:Int):String?=cues.getOrNull(index)?.takeIf{fired.add(index)}?.word
}
