// Offline Audio & Vibration Engine for "تطبيق تنظيم دراسي"
class AudioPlayerService {
  private currentAudio: HTMLAudioElement | null = null;
  private audioCtx: AudioContext | null = null;
  private isPlaying: boolean = false;

  public playSound(soundUrl: string, loop: boolean = false): void {
    this.stopSound();

    try {
      this.currentAudio = new Audio(soundUrl);
      this.currentAudio.loop = loop;
      this.currentAudio.play().then(() => {
        this.isPlaying = true;
      }).catch((err) => {
        console.warn('Audio playback error, falling back to synthesized tone:', err);
        this.playSynthesizedAlarm();
      });

      // Trigger Android vibration if supported
      if ('vibrate' in navigator) {
        navigator.vibrate([300, 150, 300, 150, 500]);
      }
    } catch (e) {
      console.warn('HTML5 Audio failed, falling back:', e);
      this.playSynthesizedAlarm();
    }
  }

  public playSynthesizedAlarm(): void {
    try {
      const AudioCtx = window.AudioContext || (window as any).webkitAudioContext;
      if (!AudioCtx) return;
      this.audioCtx = new AudioCtx();
      const osc = this.audioCtx.createOscillator();
      const gain = this.audioCtx.createGain();

      osc.type = 'sine';
      osc.frequency.setValueAtTime(587.33, this.audioCtx.currentTime); // D5
      osc.frequency.exponentialRampToValueAtTime(880, this.audioCtx.currentTime + 0.3); // A5

      gain.gain.setValueAtTime(0.5, this.audioCtx.currentTime);
      gain.gain.exponentialRampToValueAtTime(0.01, this.audioCtx.currentTime + 1.2);

      osc.connect(gain);
      gain.connect(this.audioCtx.destination);

      osc.start();
      osc.stop(this.audioCtx.currentTime + 1.2);
    } catch (e) {
      console.error('AudioContext synthesis failed:', e);
    }
  }

  public stopSound(): void {
    if (this.currentAudio) {
      try {
        this.currentAudio.pause();
        this.currentAudio.currentTime = 0;
      } catch (e) {}
      this.currentAudio = null;
    }
    if (this.audioCtx) {
      try {
        this.audioCtx.close();
      } catch (e) {}
      this.audioCtx = null;
    }
    if ('vibrate' in navigator) {
      navigator.vibrate(0);
    }
    this.isPlaying = false;
  }

  public getIsPlaying(): boolean {
    return this.isPlaying;
  }
}

export const audioPlayer = new AudioPlayerService();
