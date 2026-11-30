// Egyptian General Authority of Survey (الهيئة المصرية العامة للمساحة) Offline Calculator
// Fajr: 19.5 degrees, Isha: 17.5 degrees, Asr: Shafi'i (1x shadow length)

export interface PrayerAdjustment {
  fajr: number;
  sunrise: number;
  dhuhr: number;
  asr: number;
  maghrib: number;
  isha: number;
}

export interface PrayerTimes {
  fajr: string;
  sunrise: string;
  dhuhr: string;
  asr: string;
  maghrib: string;
  isha: string;
  nextPrayer: string;
  nextPrayerTime: string;
  timeRemaining: string;
}

// Convert degrees to radians and vice-versa
const d2r = (d: number) => (d * Math.PI) / 180.0;
const r2d = (r: number) => (r * 180.0) / Math.PI;

export function calculateEgyptianPrayerTimes(
  date: Date = new Date(),
  lat: number = 30.0444, // Cairo default
  lng: number = 31.2357,
  adjustments: PrayerAdjustment = { fajr: 0, sunrise: 0, dhuhr: 0, asr: 0, maghrib: 0, isha: 0 }
): PrayerTimes {
  // Day of year
  const start = new Date(date.getFullYear(), 0, 0);
  const diff = (date.getTime() - start.getTime()) + ((start.getTimezoneOffset() - date.getTimezoneOffset()) * 60 * 1000);
  const dayOfYear = Math.floor(diff / (1000 * 60 * 60 * 24));

  // Solar declination & Equation of time
  const B = (360 / 365) * (dayOfYear - 81);
  const EoT = 9.87 * Math.sin(d2r(2 * B)) - 7.53 * Math.cos(d2r(B)) - 1.5 * Math.sin(d2r(B)); // minutes
  const delta = 23.45 * Math.sin(d2r((360 / 365) * (dayOfYear - 81))); // degrees

  // Solar noon in local Egyptian time (UTC+2 or local timezone)
  const tzOffset = -date.getTimezoneOffset() / 60; // typically +2
  const solarNoonMinutes = 720 - (4 * lng) - EoT + (tzOffset * 60);

  // Helper to compute hour angle
  const getHourAngle = (angle: number) => {
    const cosHA = (Math.sin(d2r(angle)) - Math.sin(d2r(lat)) * Math.sin(d2r(delta))) /
                  (Math.cos(d2r(lat)) * Math.cos(d2r(delta)));
    if (cosHA > 1 || cosHA < -1) return 0;
    return r2d(Math.acos(cosHA)) * 4; // minutes
  };

  // Egyptian Authority angles:
  // Fajr: sun is 19.5 degrees below horizon
  const fajrHA = getHourAngle(-19.5);
  // Sunrise/Sunset: sun zenith is ~90.833 degrees (-0.833 deg)
  const sunHA = getHourAngle(-0.833);
  // Asr: shadow = 1 + shadow at noon
  const noonSunAltitude = 90 - Math.abs(lat - delta);
  const asrAltitude = r2d(Math.atan(1 / (1 + Math.tan(d2r(90 - noonSunAltitude)))));
  const asrHA = getHourAngle(asrAltitude);
  // Isha: sun is 17.5 degrees below horizon
  const ishaHA = getHourAngle(-17.5);

  const formatMinutes = (m: number, adj: number = 0) => {
    let total = Math.round(m + adj);
    while (total < 0) total += 1440;
    total = total % 1440;
    const hours = Math.floor(total / 60);
    const mins = total % 60;
    const period = hours >= 12 ? 'م' : 'ص';
    const displayHours = hours % 12 === 0 ? 12 : hours % 12;
    return `${displayHours.toString().padStart(2, '0')}:${mins.toString().padStart(2, '0')} ${period}`;
  };

  const toTotalMinutes = (m: number, adj: number = 0) => {
    let total = Math.round(m + adj);
    while (total < 0) total += 1440;
    return total % 1440;
  };

  const rawFajr = solarNoonMinutes - fajrHA;
  const rawSunrise = solarNoonMinutes - sunHA;
  const rawDhuhr = solarNoonMinutes;
  const rawAsr = solarNoonMinutes + asrHA;
  const rawMaghrib = solarNoonMinutes + sunHA;
  const rawIsha = solarNoonMinutes + ishaHA;

  const fajr = formatMinutes(rawFajr, adjustments.fajr);
  const sunrise = formatMinutes(rawSunrise, adjustments.sunrise);
  const dhuhr = formatMinutes(rawDhuhr, adjustments.dhuhr);
  const asr = formatMinutes(rawAsr, adjustments.asr);
  const maghrib = formatMinutes(rawMaghrib, adjustments.maghrib);
  const isha = formatMinutes(rawIsha, adjustments.isha);

  // Determine next prayer
  const now = date.getHours() * 60 + date.getMinutes();
  const prayerList = [
    { name: 'الفجر', min: toTotalMinutes(rawFajr, adjustments.fajr), formatted: fajr },
    { name: 'الشروق', min: toTotalMinutes(rawSunrise, adjustments.sunrise), formatted: sunrise },
    { name: 'الظهر', min: toTotalMinutes(rawDhuhr, adjustments.dhuhr), formatted: dhuhr },
    { name: 'العصر', min: toTotalMinutes(rawAsr, adjustments.asr), formatted: asr },
    { name: 'المغرب', min: toTotalMinutes(rawMaghrib, adjustments.maghrib), formatted: maghrib },
    { name: 'العشاء', min: toTotalMinutes(rawIsha, adjustments.isha), formatted: isha },
  ];

  let nextP = prayerList[0];
  let diffMin = 0;
  let found = false;

  for (const p of prayerList) {
    if (p.min > now) {
      nextP = p;
      diffMin = p.min - now;
      found = true;
      break;
    }
  }

  if (!found) {
    // Next is tomorrow's Fajr
    nextP = prayerList[0];
    diffMin = (1440 - now) + prayerList[0].min;
  }

  const remH = Math.floor(diffMin / 60);
  const remM = diffMin % 60;
  const timeRemaining = `${remH} س و ${remM} د`;

  return {
    fajr,
    sunrise,
    dhuhr,
    asr,
    maghrib,
    isha,
    nextPrayer: nextP.name,
    nextPrayerTime: nextP.formatted,
    timeRemaining
  };
}
