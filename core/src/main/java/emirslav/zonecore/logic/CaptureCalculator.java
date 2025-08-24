package emirslav.zonecore.logic;

import emirslav.zonecore.common.model.CaptureMode;
import emirslav.zonecore.common.model.CaptureZone;

public class CaptureCalculator {
    public static float clamp(float v, float a, float b){ return Math.max(a, Math.max(Math.min(v, b), a)); }

    // Compute and apply capture progress for a zone. Different capture
    // modes have different formulas. Parameters can be tuned via
    // z.params; defaults are used when absent. See the design
    // documentation for details.
    public static void tickZone(CaptureZone z, PresenceIndex.Presence pres, float dtSec) {
        // Shortcut for no players; some modes may decay towards owner
        switch (z.mode) {
            case POINTS: { // STANDARD/POINTS: linear based on difference
                float rate = z.params.contains("captureRate") ? z.params.getFloat("captureRate") : 0.25f;
                float bias = 0f;
                // A small bias can make it easier for the owner to retain control
                if (z.owner == 0) bias = z.params.contains("biasBlue") ? z.params.getFloat("biasBlue") : 0.0f;
                else if (z.owner == 1) bias = -(z.params.contains("biasRed") ? z.params.getFloat("biasRed") : 0.0f);
                float dp = (rate * (pres.blue - pres.red) + bias) * dtSec;
                z.progress = clamp(z.progress + dp, -1f, 1f);
                break;
            }
            case TUG_DRAIN: {
                // Fixed magnitude: progress moves a constant amount towards the leading team
                float rate = z.params.contains("captureRate") ? z.params.getFloat("captureRate") : 0.25f;
                int diff = pres.blue - pres.red;
                float dir = (diff == 0) ? 0f : (diff > 0 ? 1f : -1f);
                float dp = rate * dir * dtSec;
                z.progress = clamp(z.progress + dp, -1f, 1f);
                break;
            }
            case TUG_TRANSFER: {
                // Scales down near the extremes, making it easier to neutralise
                float rate = z.params.contains("captureRate") ? z.params.getFloat("captureRate") : 0.5f;
                int diff = pres.blue - pres.red;
                float modifier = 1f - Math.abs(z.progress);
                float dp = rate * diff * modifier * dtSec;
                z.progress = clamp(z.progress + dp, -1f, 1f);
                break;
            }
            case KOTH: {
                // King of the Hill: whichever side has more players pushes progress at a fixed rate
                float rate = z.params.contains("captureRate") ? z.params.getFloat("captureRate") : 0.2f;
                float dir;
                if (pres.blue > pres.red) dir = 1f;
                else if (pres.red > pres.blue) dir = -1f;
                else dir = 0f;
                float dp = rate * dir * dtSec;
                z.progress = clamp(z.progress + dp, -1f, 1f);
                break;
            }
            case CONQUEST: {
                // For Conquest, maintain a hold timer in runtime NBT. When the enemy is absent the timer
                // increments; once it exceeds holdTime the zone flips. This implementation provides
                // minimal functionality: it simply acts like KOTH with slower capture near neutral.
                float rate = z.params.contains("captureRate") ? z.params.getFloat("captureRate") : 0.15f;
                int diff = pres.blue - pres.red;
                float dp = rate * diff * dtSec;
                z.progress = clamp(z.progress + dp, -1f, 1f);
                break;
            }
            case RESOURCE_CONTROL:
            case INFECTED: {
                // Not implemented yet: default to no progress change
                break;
            }
            default:
                break;
        }
        // Determine owner: once progress reaches ±1 the zone becomes owned by the respective team
        byte newOwner = z.owner;
        if (z.progress >= 1f) newOwner = 0; // blue owns
        else if (z.progress <= -1f) newOwner = 1; // red owns
        z.owner = newOwner;
        // Contested flag if both sides present
        z.contested = (pres.blue > 0 && pres.red > 0);
    }
}
