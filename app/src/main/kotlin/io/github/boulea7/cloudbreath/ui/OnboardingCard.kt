package io.github.boulea7.cloudbreath.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.pico.spatial.ui.design.Button
import com.pico.spatial.ui.design.ButtonDefaults
import com.pico.spatial.ui.design.Text
import io.github.boulea7.cloudbreath.i18n.CloudbreathCopy
import io.github.boulea7.cloudbreath.tokens.CloudbreathTokens
import io.github.boulea7.cloudbreath.tokens.cloudGlassSurface
import io.github.boulea7.cloudbreath.tokens.spatialHitTarget

/**
 * Lightweight first-run three-step guide (onboarding P1 #2). It owns its own
 * warm scrim: tapping the dim area consumes the event and never dismisses the
 * card — dismissal happens only through the primary action (which also starts
 * the first session) or the secondary "look around" action, both of which set
 * `onboardingSeen` via the controller. The card reuses the same 560dp glass
 * language as [EndConfirmCard] / [CompletionPanel] and every token / PICO
 * control; no new assets or APIs.
 */
@Composable
fun FirstRunOnboardingCard(
    copy: CloudbreathCopy,
    textScale: Float,
    opaque: Boolean,
    onPrimary: () -> Unit,
    onSecondary: () -> Unit,
) {
    // The full-window warm scrim is a modal tap-catcher (taps are consumed and
    // deliberately never dismiss the guide); the card's two real PICO Buttons
    // are the only actions, so this raw clickable Box is an approved CE-010
    // exception rather than a redrawn standard button.
    // spatial-lint-disable-next-line CE-010
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CloudbreathTokens.Scrim)
            // Scrim taps are consumed but do not close the guide.
            .clickable { },
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .width(560.dp)
                .cloudGlassSurface(
                    shape = RoundedCornerShape(CloudbreathTokens.RadiusWindow),
                    fill = CloudbreathTokens.GlassElevated,
                    opaque = opaque,
                )
                .padding(CloudbreathTokens.WindowPadding + 8.dp),
            verticalArrangement = Arrangement.spacedBy(CloudbreathTokens.GapMin),
        ) {
            Text(
                text = copy.onboardingTitle,
                fontSize = CloudbreathTokens.scaled(CloudbreathTokens.TitleSize, textScale),
                fontWeight = CloudbreathTokens.StrongWeight,
                color = CloudbreathTokens.TextPrimary,
            )

            OnboardingStepRow(number = 1, text = copy.onboardingStep1, textScale = textScale)
            OnboardingStepRow(number = 2, text = copy.onboardingStep2, textScale = textScale)
            OnboardingStepRow(number = 3, text = copy.onboardingStep3, textScale = textScale)

            Text(
                text = copy.onboardingInputHint,
                fontSize = CloudbreathTokens.scaled(CloudbreathTokens.MetaSize, textScale),
                fontWeight = CloudbreathTokens.BodyWeight,
                color = CloudbreathTokens.TextMuted,
            )
            Text(
                text = copy.onboardingSafety,
                fontSize = CloudbreathTokens.scaled(CloudbreathTokens.MetaSize, textScale),
                fontWeight = CloudbreathTokens.BodyWeight,
                color = CloudbreathTokens.TextMuted,
                maxLines = 2,
            )

            Button(
                onClick = onPrimary,
                modifier = Modifier
                    .fillMaxWidth()
                    .spatialHitTarget(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = CloudbreathTokens.AccentSurface,
                    contentColor = CloudbreathTokens.TextOnAccent,
                ),
            ) {
                Text(
                    text = copy.onboardingPrimary,
                    fontSize = CloudbreathTokens.scaled(CloudbreathTokens.BodySize, textScale),
                    fontWeight = CloudbreathTokens.StrongWeight,
                )
            }
            Button(
                onClick = onSecondary,
                modifier = Modifier
                    .fillMaxWidth()
                    .spatialHitTarget(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = CloudbreathTokens.GlassControl,
                    contentColor = CloudbreathTokens.TextPrimary,
                ),
            ) {
                Text(
                    text = copy.onboardingSecondary,
                    fontSize = CloudbreathTokens.scaled(CloudbreathTokens.BodySize, textScale),
                    fontWeight = CloudbreathTokens.StrongWeight,
                )
            }
        }
    }
}

/** One numbered guide row: 28dp brand-blue circle with a white numeral + copy. */
@Composable
private fun OnboardingStepRow(number: Int, text: String, textScale: Float) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(CloudbreathTokens.AccentSurface),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = number.toString(),
                fontSize = CloudbreathTokens.scaled(CloudbreathTokens.MetaSize, textScale),
                fontWeight = CloudbreathTokens.StrongWeight,
                color = CloudbreathTokens.TextOnAccent,
            )
        }
        Text(
            text = text,
            modifier = Modifier.weight(1f),
            fontSize = CloudbreathTokens.scaled(CloudbreathTokens.BodySize, textScale),
            fontWeight = CloudbreathTokens.BodyWeight,
            color = CloudbreathTokens.TextSecondary,
            lineHeight = CloudbreathTokens.scaled(CloudbreathTokens.BodySize, textScale) * 1.45f,
            maxLines = 4,
        )
    }
}
