package com.milo.core

/** Small, session-only factual scene notes. Never retains images. */
class SceneMemory {
 enum class Region { FRONT, TABLE, REAR, AROUND }
 private data class Scene(val request:String,val location:String,val facts:String,val at:Long,val region:Region)
 private val scenes=ArrayDeque<Scene>()
 private var offer:Pair<String,Region>?=null
 fun clear(){scenes.clear();offer=null}
 private fun region(words:String):Region {
  val plan=ObservationIntent.plan(words,semanticObservation=true)
  return when{plan?.action==TableAction.AROUND->Region.AROUND;plan?.look?.rear==true->Region.REAR;plan?.action==TableAction.LOOK||(plan?.look?.pitch?:0f)>=50f->Region.TABLE;else->Region.FRONT}
 }
 fun remember(request:String,location:String,facts:String,now:Long){
  if(facts.isBlank())return
  scenes.addLast(Scene(request.take(300),location.take(700),facts.take(1800),now,region(request)))
  while(scenes.size>3)scenes.removeFirst()
 }
 fun contextFor(words:String,now:Long):String? {
  if(scenes.isEmpty()||VisualIntent.hearingCheck(words)||VisualIntent.seeingCheck(words))return null
  val s=VisualIntent.normalized(words)
  val recall=Regex("\\bwhat (?:does|did) (?:it|that|this) look like\\b|^what did you look at|^do you remember").containsMatchIn(s)
  if(Regex("\\b(?:another|different|new) (?:table|desk|drawing|sketch|room|thing|object)|\\b(?:changed|moved|replaced)\\b").containsMatchIn(s))return null
  if(!recall&&!VisualIntent.conversationOnly(words)&&Regex("\\b(look|peek|glance|scan|inspect|examine|photograph|capture|turn|trun|pan|tilt|move)\\b|\\b(?:take|click|snap) (?:a |the |another |new )?(?:photo|picture)\\b").containsMatchIn(s))return null
  val question=recall||VisualIntent.freshView(words)||VisualIntent.previousView(words)||Regex("^(?:what did you (?:see|find)|what was there|tell me more)[.!? ]*$").matches(s)||
   (Regex("\\b(what|whats|where|which|how many|is|does|tell me|can you describe)\\b").containsMatchIn(s)&&
    s.split(' ').any{it.length>=4&&it !in setOf("what","where","which","does","have","this","that","there","about","please","milo")&&scenes.any{scene->Regex("\\b"+Regex.escape(it)+"\\b").containsMatchIn(scene.facts.lowercase()+" "+scene.request.lowercase())}})
  if(!question)return null
  val wanted=region(words)
  val scene=scenes.lastOrNull{when(wanted){Region.REAR->it.region==Region.REAR;Region.TABLE->it.region in setOf(Region.TABLE,Region.AROUND)||Regex("(?i)\\b(table|desk|tabletop)\\b").containsMatchIn(it.facts);Region.AROUND->it.region==Region.AROUND;else->true}}?:return null
  return "Earlier observation, ${(now-scene.at).coerceAtLeast(0)/1000}s ago. Request: ${scene.request}\nObserved bearings/location: ${scene.location}\nRecorded visual facts: ${scene.facts}"
 }
 fun offerRefresh(question:String,reply:String){
  offer=if(Regex("(?i)(?:want|like|shall|should).*(?:look|check|see).*(?:closer|again)|(?:look|check).*again\\?").containsMatchIn(reply))question to region(question) else null
 }
 fun confirmedRefresh(words:String):String? {
  val pending=offer;offer=null
  if(pending==null)return null
  val yes=Regex("^(?:yes|yeah|yep|sure|okay|ok|please|yes please|go ahead)[.! ]*$",RegexOption.IGNORE_CASE).matches(words.trim())
  val closer=Regex("^(?:please |milo |can you )*(?:look|check|see)(?: a little)? (?:closer|again)(?: please)?[.! ]*$",RegexOption.IGNORE_CASE).matches(words.trim())
  if(!yes&&!closer)return null
  val place=when(pending.second){Region.TABLE->"on the table";Region.REAR->"behind you";Region.AROUND->"in front";else->"in front"}
  return "Look closer $place. ${pending.first}"
 }
}
