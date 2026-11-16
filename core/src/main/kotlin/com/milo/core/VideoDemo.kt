package com.milo.core

enum class DemoStory { CHAT, SHORT, LONG, BEDTIME, OPENING }
data class DemoTurn(val story:DemoStory=DemoStory.CHAT,val actor:Boolean=false,val interview:Boolean=false,
                    val part:Int=1,val context:String="",val explicitSize:Boolean=false,val production:Boolean=false) {
    val maxWords get()=when(story){DemoStory.SHORT->if(production)64 else 25;DemoStory.LONG->if(production)120 else 60;DemoStory.BEDTIME->50;DemoStory.OPENING->85;else->if(production)24 else 55}
    val minWords get()=when(story){DemoStory.SHORT->if(production)48 else 1;DemoStory.LONG->if(production)100 else 50;DemoStory.BEDTIME->50;else->1}
}

/** Filming behavior state; snapshots are immutable across asynchronous requests. */
class VideoDemoSession {
    var actor=false;private set
    var interviewing=false;private set
    var bedtime=false;private set
    var sections=0;private set
    private var previousStory=DemoStory.CHAT
    private var premise=""
    private val fragments=ArrayDeque<String>()
    fun actorMode(on:Boolean){actor=on;interviewing=false}
    fun stopStory(){bedtime=false;sections=0;previousStory=DemoStory.CHAT;premise="";fragments.clear()}
    fun stop(){stopStory();interviewing=false}
    fun turn(words:String):DemoTurn {
        val line=words.lowercase().replace('’','\'')
        val opening=actor&&Regex("^\\s*(?:hey\\s+)?(?:milo\\s+)?action(?:\\s+milo)?[.! ]*$").matches(line)
        val continuation=previousStory!=DemoStory.CHAT&&continuation(words)
        val explaining=Regex("\\b(what is|what's|what does|what can|how does|how do you|explain|describe your|tell me about your|do you have|can you do)\\b").containsMatchIn(line)
        val sleep=!explaining&&Regex("\\b(bed[ -]?time story|bed time story|story.*bed[ -]?time|keep (?:telling|going).*story|story until.*(?:sleep|stop)|read me to sleep)\\b").containsMatchIn(line.replace("stories","story"))
        val long=Regex("\\b(long(?:er)?|full|complete|detailed|fifty|sixty|50|60)\\b.*\\bstor|\\bstor(?:y|ies)\\b.*\\b(long(?:er)?|50|60)|\\b(?:i have (?:lots of |plenty of )?time|take your time)\\b").containsMatchIn(line)
        val short=Regex("\\b(short|quick|tiny|brief|25|twenty five)\\b.*\\bstor|\\bstor(?:y|ies)\\b.*\\b(short|quick|25)\\b").containsMatchIn(line)
        val story=!explaining&&Regex("\\b(story|stories|tale|fairy tale|tell.*adventure)\\b").containsMatchIn(line)||continuation
        val kind=when {opening->DemoStory.OPENING;sleep->DemoStory.BEDTIME;short&&story->DemoStory.SHORT;long&&(story||continuation)->DemoStory.LONG;continuation->previousStory;story->DemoStory.SHORT;else->DemoStory.CHAT}
        return DemoTurn(kind,actor,interviewing,if(sleep&&!continuation)1 else sections%3+1,if(opening||story&&!continuation)"" else storyContext(),short||sleep||long||explaining)
    }
    fun accept(words:String,spoken:String,kind:DemoStory){
        if(kind==DemoStory.OPENING){stopStory();interviewing=true;return}
        if(kind in setOf(DemoStory.SHORT,DemoStory.LONG,DemoStory.BEDTIME)) {
            if(previousStory==DemoStory.CHAT||!continuation(words)){premise=words.take(600);fragments.clear();sections=0}
            previousStory=kind;bedtime=kind==DemoStory.BEDTIME
            fragments.addLast(spoken);while(fragments.size>6)fragments.removeFirst()
        }
    }
    fun spokenSection(){if(bedtime)sections++}
    fun nextSection()=DemoTurn(DemoStory.BEDTIME,actor,interviewing,sections%3+1,storyContext(),true)
    private fun storyContext()=if(fragments.isEmpty())"" else "Original request: $premise\nRecent story sections:\n"+fragments.joinToString("\n")
    companion object {
        private fun continuation(words:String)=Regex("(?i)^\\s*(?:yes|yeah|yep|sure|please|yes please|tell me more|more please)[.!? ]*$").matches(words)||Regex("(?i)\\b(continue|carry on|go on|what happens next|then what|make it longer|more of (?:the|that) story|finish (?:the|that) story)\\b").containsMatchIn(words)
        fun blocksMovement(words:String)=Regex("(?i)\\b(don['’]t|do not|never|cancel|not now)\\b.*\\b(turn|move|look|nod|shake|photograph|photo|capture|demonstrate)\\b|^\\s*(?:no|nope)\\b").containsMatchIn(words)
        fun stopRequest(words:String):Boolean {
            val line=words.lowercase().replace('’','\'').replace(Regex("[^a-z ]")," ").replace(Regex("\\s+")," ").trim()
            return Regex("^(?:(?:hey|milo|please|okay|ok|can you|could you|would you|will you|i want you to|let s) )*(?:stop|pause|cut|enough|that s enough|enough for now|be quiet|stop talking|stop (?:the |your )?(?:story|stories|bedtime story|talking)|pause (?:the |your )?story|no more stories|end (?:the )?(?:story|interview|take))(?:(?: please| milo| now))*$").matches(line)
        }
    }
}

enum class HeadAct { NONE, NOD, SHAKE, DEMONSTRATE, STOP }
/** Requested performances own both axes temporarily, then return to the saved pose. */
class HeadPerformance {
    var active=false;private set
    var failed=false;private set
    private var goals=emptyList<Drive>()
    private var index=0
    private var began=0L
    private var stable=0L
    private var quick=false
    var synchronizedSpeech=false;private set
    private var voiceBegan=false
    private var voiceDone=false
    val cueIndex get()=if(active&&synchronizedSpeech)index else -1
    val cueText get()=if(!active||!synchronizedSpeech)"" else when(index){0->"I can look left.";2->"I can look right.";4->"I can look up.";6->"And I can look down.";else->""}
    fun voiceStarted(){if(active&&synchronizedSpeech)voiceBegan=true}
    fun voiceFinished(){if(active&&synchronizedSpeech)voiceDone=true}
    fun cancel(){active=false;failed=false;goals=emptyList();stable=0L;synchronizedSpeech=false;voiceBegan=false;voiceDone=false}
    fun start(act:HeadAct,yaw:Float,pitch:Float,now:Long,syncSpeech:Boolean=false,fast:Boolean=false,maxPitch:Float=37.5f):Boolean {
        cancel()
        if(act !in setOf(HeadAct.NOD,HeadAct.SHAKE,HeadAct.DEMONSTRATE)||!yaw.isFinite()||!pitch.isFinite()||!maxPitch.isFinite()||maxPitch !in 0f..80f||yaw !in -67.5f..67.5f||pitch !in -37.5f..maxPitch)return false
        quick=fast&&act!=HeadAct.DEMONSTRATE
        val offsets=when(act){HeadAct.NOD->if(quick)listOf(Drive(0f,5f),Drive(0f,-5f),Drive(0f,5f),Drive(0f,-5f),Drive())else listOf(Drive(0f,6f),Drive(0f,-6f),Drive());HeadAct.SHAKE->if(quick)listOf(Drive(-7f,0f),Drive(7f,0f),Drive(-7f,0f),Drive(7f,0f),Drive())else listOf(Drive(-10f,0f),Drive(10f,0f),Drive());else->listOf(Drive(-20f,0f),Drive(),Drive(20f,0f),Drive(),Drive(0f,-15f),Drive(),Drive(0f,15f),Drive())}
        goals=offsets.map{Drive((yaw+it.yaw).coerceIn(-67.5f,67.5f),(pitch+it.pitch).coerceIn(-37.5f,maxPitch))}
        index=0;began=now;active=true;synchronizedSpeech=syncSpeech&&act==HeadAct.DEMONSTRATE;return true
    }
    fun update(yaw:Float,pitch:Float,fresh:Boolean,connected:Boolean,calibrated:Boolean,moving:Boolean,now:Long):Drive {
        if(!active)return Drive()
        if(!fresh||!connected||!calibrated||!yaw.isFinite()||!pitch.isFinite()||now-began>20_000L){active=false;failed=true;return Drive()}
        if(synchronizedSpeech&&cueText.isNotEmpty()&&!voiceBegan)return Drive()
        val target=goals[index];val dy=target.yaw-yaw;val dp=target.pitch-pitch
        if(kotlin.math.abs(dy)<=1f&&kotlin.math.abs(dp)<=1f){
            if(moving&&!quick)stable=0L else if(stable==0L)stable=now
            if(stable>0L&&now-stable>=(if(quick)40L else 200L)&&(!synchronizedSpeech||cueText.isEmpty()||voiceDone)){
                index++;stable=0L;began=now;voiceBegan=false;voiceDone=false;if(index==goals.size)active=false
            }
            return Drive()
        }
        stable=0L
        return Drive(if(kotlin.math.abs(dy)<=1f)0f else (dy*(if(quick).04f else .012f)).coerceIn(if(quick)-.32f else -.16f,if(quick).32f else .16f),if(kotlin.math.abs(dp)<=1f)0f else (dp*(if(quick).04f else .012f)).coerceIn(if(quick)-.28f else -.12f,if(quick).28f else .12f))
    }
}
