package com.milo.core

/** A model may choose camera bearings only after a user actually asks to observe. */
object VisualIntent {
 fun normalized(words:String)=ProductionPresence.address(words).lowercase().replace(Regex("[^a-z ]")," ").replace(Regex("\\s+")," ").trim()
 private fun sensory(words:String,verb:String):Boolean = Regex("^(?:(?:hi|hey|hello|please|milo|okay|ok) )*(?:(?:can|could|do) you $verb me|are you able to $verb me)(?: now| clearly| okay| milo| please| at all)*$").matches(normalized(words))
 fun hearingCheck(words:String)=sensory(words,"(?:hear|here)")||Regex("^(?:(?:hey|hi|hello|milo|please) )*are you listening(?: to me)?(?: now| milo| please)*$").matches(normalized(words))
 fun seeingCheck(words:String)=sensory(words,"see")||Regex("^(?:(?:hey|hi|hello|milo|please) )*(?:can|could|do) you see my face(?: now| clearly| milo| please)*$").matches(normalized(words))
 fun conversationOnly(words:String):Boolean {
  val s=normalized(words)
  return hearingCheck(words)||Regex("\\b((?:don t|do not|never|stop) (?:(?:please|ever|keep|start) )?(?:look(?:ing)?|turn(?:ing)?|mov(?:e|ing)|take|taking|capture|capturing|inspect|scan|use)|cancel (?:the |this )?(?:photo|picture|request|movement|command)|not now|when i say|if i ask|suppose|pretend|imagine)\\b").containsMatchIn(s)||
   Regex("\\b(look forward to|look what happens next|see what i mean|see you later|i see what|let s see|we ll see)\\b").containsMatchIn(s)||
   Regex("^(?:(?:hi|hey|hello|milo|please) )*(?:are you (?:sleeping|awake|happy|sad)|what (?:can you do|is your name)|how (?:are you|does your head work))(?: now| today)*$").matches(s)||
   Regex("\\b(explain|meaning of|what does)\\b.*\\b(look|turn|move)\\b").containsMatchIn(s)
 }
 fun freshView(words:String):Boolean {
  val s=normalized(words)
  if(conversationOnly(words))return false
  val direct=Regex("\\b(?:look|scan|inspect|photograph) (?:at|around|here|there|over|under|to|on|behind|left|right|up|down|what|who|this|that|my|the)\\b").containsMatchIn(s)
  if(Regex("\\bhere you can see\\b").containsMatchIn(s))return true
  if(!direct&&Regex("\\b(?:tell|continue|read|write|make|invent)\\b.*\\b(story|tale)\\b|\\bwhat happens next\\b").containsMatchIn(s))return false
  if(direct||seeingCheck(words))return true
  if(Regex("\\b(?:turn|move|face|pan|tilt)\\b.*\\b(?:see|inspect|examine|describe|identify|tell me (?:what|who))\\b").containsMatchIn(s))return true
  if(Regex("\\b(?:have|take) (?:a |another )?(?:look|peek|glance)|\\b(?:peek|glance|inspect|examine) (?:at|over|here|there|my|the|this|that)|\\bcheck (?:this|that|it) out|\\b(?:show me|tell me) what|\\bshow me (?:the|my|this|that)\\b").containsMatchIn(s))return true
  if(Regex("\\b(how do i look|what am i wearing)\\b").containsMatchIn(s))return true
  return Regex("\\b(?:take|click|snap|capture) (?:a |the |another |one )?(?:photo|picture)\\b|\\b(?:see|check|describe|watch|find|locate) (?:what|who|this|that|my|our|the|me)\\b|\\b(?:what|who) (?:is|are|s) (?:this|that|on|behind|in front|to|at)\\b|\\bwhat (?:can |do )?you see\\b|\\b(?:i am|i m) (?:showing|holding)\\b|\\bpointing (?:at|to|toward)\\b").containsMatchIn(s)
 }
 fun previousView(words:String):Boolean {
  if(hearingCheck(words)||seeingCheck(words))return false
  val s=normalized(words)
  return Regex("\\bwhat (?:colou?r|size|shape)|\\b(?:is|was) (?:it|that|this) (?:a |an )?|\\b(?:describe|tell me more about) (?:it|that|this)\\b|\\b(?:no|yes|it is|that is) (?:a |an |my )?(?:rabbit|bunny|puppy|dog|cat|drawing|sketch)\\b").containsMatchIn(s)
 }
}
