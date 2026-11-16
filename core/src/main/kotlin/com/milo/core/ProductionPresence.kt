package com.milo.core

/** Visual standby is independent of motor calibration and microphone readiness. */
class ProductionPresence {
    enum class Phase { AWAKE, WAKING, BORED, DROWSY, DOZING, SLEEP, PEEK }
    private var lastInteraction=Long.MIN_VALUE
    private var idleAt=0L
    private var wakingUntil=0L
    fun sleep(now:Long,immediate:Boolean=false){lastInteraction=Long.MIN_VALUE;idleAt=now-(if(immediate)8000L else 0L);wakingUntil=0L}
    fun engage(now:Long){lastInteraction=now;wakingUntil=now+900L}
    fun keepAwake(now:Long){lastInteraction=now}
    fun phase(now:Long):Phase {
        if(lastInteraction!=Long.MIN_VALUE&&now-lastInteraction<25_000L)return if(now<wakingUntil)Phase.WAKING else Phase.AWAKE
        val start=if(lastInteraction==Long.MIN_VALUE)idleAt else lastInteraction+25_000L
        return when((now-start).coerceAtLeast(0L)%48_000L){
            in 0L..2499L->Phase.BORED
            in 2500L..4999L->Phase.DROWSY
            in 5000L..7999L->Phase.DOZING
            in 8000L..27_999L->Phase.SLEEP
            in 28_000L..30_499L->Phase.PEEK
            in 30_500L..32_999L->Phase.DROWSY
            else->Phase.SLEEP
        }
    }
    companion object {
        fun address(words:String):String {
            val start=Regex("(?i)^(\\s*(?:(?:hi|hey|hello|okay|ok|bye|goodbye|goodnight)\\s+)?)my\\s+love(?=\\s*(?:[,!?.]|$)|\\s+(?:look|stop|tell|can|could|what|how|are|do|let|turn|show|see|wake|sleep|play)\\b)")
            return words.replace(start){it.groupValues[1]+"Milo"}
                .replace(Regex("(?i)([, ]+)my\\s+love([.!?]*)\\s*$")){it.groupValues[1]+"Milo"+it.groupValues[2]}
        }
        fun goodbye(words:String)=Regex("(?i)^\\s*(?:(?:okay|ok|hey)\\s+)?(?:bye(?:[ -]bye)?|goodbye|good[ -]?night|see you(?: later)?)(?:[, ]+milo)?[.! ]*$").matches(address(words))
    }
}
