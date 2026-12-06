package fun.bloodysmp.recoder.voice;

import de.maxhenkel.voicechat.api.VoicechatPlugin;
import de.maxhenkel.voicechat.api.events.ClientReceiveSoundEvent;
import de.maxhenkel.voicechat.api.events.ClientSoundEvent;
import de.maxhenkel.voicechat.api.events.EventRegistration;
import fun.bloodysmp.recoder.recording.RecorderManager;

/**
 * Client-side Simple Voice Chat bridge.
 *
 * ClientSoundEvent is the local microphone stream before it is encoded.
 * ClientReceiveSoundEvent variants are decoded incoming voice streams before
 * they are played locally.
 */
public final class RecorderVoicechatPlugin implements VoicechatPlugin {
    @Override
    public String getPluginId() {
        return "recoder";
    }

    @Override
    public void registerEvents(EventRegistration registration) {
        registration.registerEvent(
                ClientSoundEvent.class,
                event -> RecorderManager.captureMicrophone(event.getRawAudio()),
                0
        );

        registration.registerEvent(
                ClientReceiveSoundEvent.EntitySound.class,
                event -> RecorderManager.captureReceivedVoice(event.getRawAudio()),
                0
        );

        registration.registerEvent(
                ClientReceiveSoundEvent.LocationalSound.class,
                event -> RecorderManager.captureReceivedVoice(event.getRawAudio()),
                0
        );

        registration.registerEvent(
                ClientReceiveSoundEvent.StaticSound.class,
                event -> RecorderManager.captureReceivedVoice(event.getRawAudio()),
                0
        );
    }
}
