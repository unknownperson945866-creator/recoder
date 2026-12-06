package fun.bloodysmp.recoder.voice;

import de.maxhenkel.voicechat.api.VoicechatPlugin;
import de.maxhenkel.voicechat.api.events.ClientReceiveSoundEvent;
import de.maxhenkel.voicechat.api.events.ClientSoundEvent;
import de.maxhenkel.voicechat.api.events.EventRegistration;
import fun.bloodysmp.recoder.recording.RecorderManager;

/** Bridges Simple Voice Chat's decoded client audio events to the recorder. */
public final class RecorderVoicechatPlugin implements VoicechatPlugin {
    @Override
    public String getPluginId() {
        return "recoder";
    }

    @Override
    public void registerEvents(EventRegistration registration) {
        registration.registerEvent(ClientSoundEvent.class,
            event -> RecorderManager.captureMicrophone(event.getRawAudio()), 0);

        registration.registerEvent(ClientReceiveSoundEvent.EntitySound.class,
            event -> RecorderManager.captureReceivedVoice(event.getRawAudio()), 0);
        registration.registerEvent(ClientReceiveSoundEvent.LocationalSound.class,
            event -> RecorderManager.captureReceivedVoice(event.getRawAudio()), 0);
        registration.registerEvent(ClientReceiveSoundEvent.StaticSound.class,
            event -> RecorderManager.captureReceivedVoice(event.getRawAudio()), 0);
    }
}
