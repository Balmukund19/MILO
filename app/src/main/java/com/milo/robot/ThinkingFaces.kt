package com.milo.robot

/** A shuffled deck uses every thinking expression before repeating one. */
internal class ThinkingFaces {
 private val labels=FaceEmotion.entries.filter{it.key.startsWith("thinking")}.map{it.label}
 private val remaining=ArrayDeque<String>()
 private var shown="Thinking"
 private var until=0L
 fun next(now:Long):String {
  if(remaining.isEmpty()){
   val deck=labels.shuffled().toMutableList()
   if(deck.first()==shown){val first=deck.removeAt(0);deck.add(first)}
   remaining.addAll(deck)
  }
  shown=remaining.removeFirst();until=now+kotlin.random.Random.nextLong(1100,2101)
  return shown
 }
 fun current(now:Long)=if(now>=until)next(now)else shown
}
