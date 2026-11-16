package com.milo.core

data class ObservationPlan(val look:LookGoal?=null,val action:TableAction=TableAction.NONE)

/** Table requests use one fixed downward view; other directions keep their existing routing. */
object ObservationIntent {
 fun plan(words:String,semanticObservation:Boolean=false):ObservationPlan? {
  if(VisualIntent.conversationOnly(words)||VisualIntent.seeingCheck(words))return null
  val s=VisualIntent.normalized(words).replace("right here","here")
  fun has(pattern:String)=Regex("\\b(?:$pattern)\\b").containsMatchIn(s)
  val left=has("left|leftward");val right=has("right|righ|rightward")
  val up=has("up|above|upward|ceiling");val down=has("down|below|downward|floor")
  val yaw=if(left&&!right)-35f else if(right&&!left)35f else 0f
  val observe=semanticObservation||VisualIntent.freshView(words)
  if(!observe){
   if(has("turn|trun|move|tilt|face|pan")&&!has("what|who|why|how|see|look|check|inspect|examine|describe|find|locate|tell|show|demonstrate|could happen|would happen")){
    val action=when{left&&!right->TableAction.LEFT;right&&!left->TableAction.RIGHT;up&&!down->TableAction.UP;down&&!up->TableAction.DOWN;else->return null}
    return ObservationPlan(action=action)
   }
   return null
  }
  if(has("around|surroundings|scan the room")&&!has("table|tabletop|table top|desk|desktop|worktop|workbench|laptop|tablet|drawing|sketch"))return ObservationPlan(action=TableAction.AROUND)
  if(has("behind|rear camera|back camera"))return ObservationPlan(LookGoal(rear=true))
  val held=has("in my hands|in my hand|my hands|holding|held|holding up|in front|at me|my face|how do i look|what am i wearing")
  val table=has("table|tabletop|table top|desk|desktop|worktop|workbench|work surface|down here|down there")
  val tabletopObject=has("laptop|computer|keyboard|mouse|notebook|book|tablet|cup|mug|bottle|plate|bowl|pen|pencil|crayon|paper|toy|puzzle|lego|blocks|calculator|eraser|ruler|sketch|skech|drawn|drawing|drown|derowing|drew|painting")
  if(!held&&(table||tabletopObject||down&&!up))return ObservationPlan(action=TableAction.LOOK)
  val pitch=when{down&&!up->35f;up&&!down->-30f;else->0f}
  // A pointing/"here/there" request starts forward; the image supplies missing bearings.
  return ObservationPlan(LookGoal(yaw,pitch))
 }
}
