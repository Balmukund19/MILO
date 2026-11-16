package com.milo.core

enum class TableAction { NONE, ASK, LOOK, FRONT, BEHIND, AROUND, LEFT, RIGHT, UP, DOWN, DECLINE }

/** Location cues act once; only genuinely ambiguous showing requests ask. */
class TableDialogue {
    companion object { const val QUESTION = "Are you showing something on the table?" }
    private var pending:String?=null
    private var expires=0L
    private var scene=TableAction.NONE
    private var sceneUntil=0L
    fun photoTaken(location:TableAction,now:Long){scene=location;sceneUntil=now+120_000L}
    fun reset(){clear();scene=TableAction.NONE;sceneUntil=0L}
    val awaitingConfirmation get()=pending!=null
    var request="";private set
    fun clear(){pending=null;expires=0L;request=""}
    fun askFor(text:String,now:Long){pending=text;expires=now+90_000L}
    fun accept(text:String,now:Long):TableAction {
        if(pending!=null&&now>expires)clear()
        val line=normalize(text)
        val frontCorrection=pending!=null&&Regex("\\b(holding|held|in my hands|in front|up here)\\b").containsMatchIn(line)
        val negative=Regex("\\b(don t|do not|never|cancel|stop|not now|no thanks)\\b").containsMatchIn(line)||(Regex("^(no|nope|nah)\\b").containsMatchIn(line)&&!frontCorrection)
        if(negative){val hadPending=pending!=null;clear();return if(hadPending)TableAction.DECLINE else TableAction.NONE}
        fun direct(action:TableAction):TableAction{clear();request=text;return action}
        val visual=Regex("\\b(look|see|check|show|tell|describe|what|scan)\\b").containsMatchIn(line)
        if(visual&&Regex("\\b(behind|back camera|rear camera|behind you|behind us)\\b").containsMatchIn(line))return direct(TableAction.BEHIND)
        if(visual&&Regex("\\b(around|surroundings|scan the room)\\b").containsMatchIn(line))return direct(TableAction.AROUND)
        val direction=Regex("^(?:hey |please |milo |can you |could you )*(?:turn|trun|look|move)(?: to| towards)?(?: the| your)? (left|right|righ|up|down)(?: please| milo)?$").find(line)?.groupValues?.get(1)
        if(direction!=null)return direct(when(direction){"left"->TableAction.LEFT;"right","righ"->TableAction.RIGHT;"up"->TableAction.UP;else->TableAction.DOWN})
        val table=Regex("\\b(table|desk|below|down there)\\b").containsMatchIn(line)
        val front=Regex("\\b(in front|holding|held|hands|hand|my face|at me|how do i look|right here|up here|here in|in my hands)\\b").containsMatchIn(line)
        if(pending!=null) {
            val original=pending!!
            val yes=Regex("^(yes|yeah|yep|yup|sure|correct|right|absolutely|of course|please do|go ahead|that s right)(\\b|$)").containsMatchIn(line)
            if(front || table || (yes&&!Regex("\\b(no|not)\\b").containsMatchIn(line))) {
                request=original;pending=null;return if(front)TableAction.FRONT else TableAction.LOOK
            }
            if(Regex("^(no|nope|nah|not)(\\b|$)").containsMatchIn(line)){clear();return TableAction.DECLINE}
            clear()
        }
        val showing=Regex("\\b(look|see|check|show|showing|tell|what|describe|review|how)\\b").containsMatchIn(line)
        if(showing&&table){request=text;return TableAction.LOOK}
        if(showing&&front){request=text;return TableAction.FRONT}
        if(showing&&Regex("\\b(laptop|computer|keyboard|mouse|notebook|book|books|tablet|phone|cup|mug|glass|bottle|plate|bowl|pen|pencil|crayon|paper|toy|puzzle|lego|blocks|calculator|eraser|ruler)\\b").containsMatchIn(line)){request=text;return TableAction.LOOK}
        if(Regex("\\b(take|click|snap) (a |the )?(photo|picture)\\b").containsMatchIn(line) && !Regex("\\b(sketch|drawing|drawn|painted|painting)\\b").containsMatchIn(line)) {
            request=text;return if(now<sceneUntil&&scene!=TableAction.NONE)scene else TableAction.FRONT
        }
        if(isSketchCommand(line)){request=text;return TableAction.LOOK}
        if(Regex("\\b(see this|look at this|look at that|check this out|can you see this)\\b").containsMatchIn(line)) {request=text;return TableAction.FRONT}
        val ambiguous=Regex("\\b(here you can see|what is it|what is this|what s this|this thing|what i have made|what i made|look over here|have a look)\\b").containsMatchIn(line)
        if(ambiguous){if(now<sceneUntil&&scene!=TableAction.NONE){request=text;return scene};askFor(text,now);return TableAction.ASK}
        return TableAction.NONE
    }
    private fun normalize(text:String)=text.lowercase(java.util.Locale.ROOT).replace(Regex("[^a-z ]")," ").replace(Regex("\\s+")," ").trim()
}
