package compatibility

import com.zegreatrob.tools.DeliveryEvidence
import com.zegreatrob.tools.DeliveryState
import com.zegreatrob.tools.PublishedDelivery
import com.zegreatrob.tools.advancementReasons

// Compiled against the monolithic Fingerprint artifact. Only this caller's bytecode enters the test runtime.
fun remainingPlugins(changed: String, references: Map<String, Set<String>>, accepted: String): Set<String> {
    val selected = advancementReasons(references, mapOf(changed to "changed")) { dependency, _ -> "references $dependency" }
    val history = DeliveryEvidence(DeliveryState.DEFERRED, mapOf(accepted to DeliveryState.SUCCESS))
    return PublishedDelivery.portal(selected.keys, history, false).due
}
