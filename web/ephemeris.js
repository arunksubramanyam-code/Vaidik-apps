/**
 * High-precision astronomical ephemeris engine (1:1 port of EphemerisEngine.kt & Vsop87Data.kt).
 * Implements:
 * - Jean Meeus Astronomical Algorithms (2nd Ed.)
 * - Heliocentric VSOP87D truncated series for Earth, Mercury, Venus, Mars, Jupiter, Saturn
 * - Chapront ELP-2000/82 60-term lunar periodic series
 * - IAU 1980 Nutation in longitude & obliquity + Laskar mean obliquity
 * - Mean Lunar Node (Rahu/Ketu)
 * - Lahiri (Chitra Paksha) and KP (Krishnamurti New) Ayanamsha
 * - Iterative Placidus semi-arc house cusp calculation
 */

(function (root) {
  'use strict';

  const DEG2RAD = Math.PI / 180.0;
  const RAD2DEG = 180.0 / Math.PI;

  const MONTHS_SHORT = ['Jan', 'Feb', 'Mar', 'Apr', 'May', 'Jun', 'Jul', 'Aug', 'Sep', 'Oct', 'Nov', 'Dec'];
  const WEEKDAYS_SHORT = ['Sun', 'Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat'];
  const WEEKDAYS_FULL = ['Sunday', 'Monday', 'Tuesday', 'Wednesday', 'Thursday', 'Friday', 'Saturday'];
  const VARA_SANSKRIT = ['Ravivara', 'Somavara', 'Mangalavara', 'Budhavara', 'Guruvara', 'Shukravara', 'Shanivara'];

  function normalize360(deg) {
    let d = deg % 360.0;
    if (d < 0.0) d += 360.0;
    return d;
  }

  function angularSeparation(deg1, deg2) {
    const diff = Math.abs(normalize360(deg1) - normalize360(deg2));
    return diff > 180.0 ? 360.0 - diff : diff;
  }

  function pad2(n) {
    return String(Math.floor(n)).padStart(2, '0');
  }

  function formatDegMin(deg) {
    const dNorm = normalize360(deg);
    const d = Math.floor(dNorm);
    const m = Math.floor((dNorm - d) * 60.0);
    return `${pad2(d)}°${pad2(m)}'`;
  }

  function formatTimeMinutes(totalMinutes) {
    const clamped = ((totalMinutes % 1440) + 1440) % 1440;
    return `${pad2(Math.floor(clamped / 60))}:${pad2(clamped % 60)}`;
  }

  function formatHoursToHHMM(hours) {
    return formatTimeMinutes(Math.round(hours * 60.0));
  }

  function julianDay(year, month, day, utHours) {
    let y = year;
    let m = month;
    if (m <= 2) {
      y -= 1;
      m += 12;
    }
    const a = Math.floor(y / 100.0);
    const b = 2.0 - a + Math.floor(a / 4.0);
    return (
      Math.floor(365.25 * (y + 4716)) +
      Math.floor(30.6001 * (m + 1)) +
      day +
      utHours / 24.0 +
      b -
      1524.5
    );
  }

  function dateFromJulianDay(jd) {
    const z = Math.floor(jd + 0.5);
    const alpha = Math.floor((z - 1867216.25) / 36524.25);
    const a = z < 2299161.0 ? z : z + 1.0 + alpha - Math.floor(alpha / 4.0);
    const b = a + 1524.0;
    const c = Math.floor((b - 122.1) / 365.25);
    const d = Math.floor(365.25 * c);
    const e = Math.floor((b - d) / 30.6001);

    const day = Math.floor(b - d - Math.floor(30.6001 * e));
    const month = e < 14.0 ? Math.floor(e - 1.0) : Math.floor(e - 13.0);
    const year = month > 2 ? Math.floor(c - 4716.0) : Math.floor(c - 4715.0);
    return new CivilDate(year, month, day);
  }

  class CivilDate {
    constructor(year, month, day) {
      this.year = year;
      this.month = month;
      this.day = day;
    }

    toJulianDay0h() {
      return julianDay(this.year, this.month, this.day, 0.0);
    }

    dayOfWeek() {
      const jd = this.toJulianDay0h();
      return ((Math.floor(jd + 1.5) % 7) + 7) % 7;
    }

    plusDays(days) {
      return dateFromJulianDay(this.toJulianDay0h() + days);
    }

    daysUntil(other) {
      return Math.trunc(other.toJulianDay0h() - this.toJulianDay0h());
    }

    equals(other) {
      return !!other && this.year === other.year && this.month === other.month && this.day === other.day;
    }

    compareTo(other) {
      if (this.year !== other.year) return this.year - other.year;
      if (this.month !== other.month) return this.month - other.month;
      return this.day - other.day;
    }

    formatIso() {
      return `${String(this.year).padStart(4, '0')}-${pad2(this.month)}-${pad2(this.day)}`;
    }

    formatShort() {
      const m = MONTHS_SHORT[Math.max(0, Math.min(11, this.month - 1))];
      return `${pad2(this.day)} ${m} ${String(this.year).padStart(4, '0')}`;
    }

    formatDayMonth() {
      const m = MONTHS_SHORT[Math.max(0, Math.min(11, this.month - 1))];
      return `${pad2(this.day)} ${m}`;
    }

    weekdayShort() {
      return WEEKDAYS_SHORT[this.dayOfWeek()];
    }

    weekdayFull() {
      return WEEKDAYS_FULL[this.dayOfWeek()];
    }

    varaSanskrit() {
      return VARA_SANSKRIT[this.dayOfWeek()];
    }

    static fromIso(iso) {
      const [y, m, d] = String(iso).split('-').map(Number);
      if (!y || !m || !d) return CivilDate.today(5.5);
      return new CivilDate(y, m, d);
    }

    static today(tzOffsetHours = 5.5) {
      const nowUtc = Date.now();
      const localMillis = nowUtc + Math.round(tzOffsetHours * 3600000.0);
      const jd = 2440587.5 + localMillis / 86400000.0;
      return dateFromJulianDay(jd);
    }
  }

  const LOCATION_PRESETS = [
    { name: 'Bengaluru', state: 'Karnataka', country: 'India', latitude: 12.9716, longitude: 77.5946, tzOffsetHours: 5.5, tzLabel: 'IST', ianaTz: 'Asia/Kolkata' },
    { name: 'Chennai', state: 'Tamil Nadu', country: 'India', latitude: 13.0827, longitude: 80.2707, tzOffsetHours: 5.5, tzLabel: 'IST', ianaTz: 'Asia/Kolkata' },
    { name: 'Mumbai', state: 'Maharashtra', country: 'India', latitude: 19.0760, longitude: 72.8777, tzOffsetHours: 5.5, tzLabel: 'IST', ianaTz: 'Asia/Kolkata' },
    { name: 'New Delhi', state: 'Delhi', country: 'India', latitude: 28.6139, longitude: 77.2090, tzOffsetHours: 5.5, tzLabel: 'IST', ianaTz: 'Asia/Kolkata' },
    { name: 'Hyderabad', state: 'Telangana', country: 'India', latitude: 17.3850, longitude: 78.4867, tzOffsetHours: 5.5, tzLabel: 'IST', ianaTz: 'Asia/Kolkata' },
    { name: 'Mysuru', state: 'Karnataka', country: 'India', latitude: 12.2958, longitude: 76.6394, tzOffsetHours: 5.5, tzLabel: 'IST', ianaTz: 'Asia/Kolkata' },
    { name: 'Varanasi', state: 'Uttar Pradesh', country: 'India', latitude: 25.3176, longitude: 82.9739, tzOffsetHours: 5.5, tzLabel: 'IST', ianaTz: 'Asia/Kolkata' },
    { name: 'Kolkata', state: 'West Bengal', country: 'India', latitude: 22.5726, longitude: 88.3639, tzOffsetHours: 5.5, tzLabel: 'IST', ianaTz: 'Asia/Kolkata' },
    { name: 'London', state: 'England', country: 'United Kingdom', latitude: 51.5072, longitude: -0.1276, tzOffsetHours: 0.0, tzLabel: 'GMT', ianaTz: 'Europe/London' },
    { name: 'New York', state: 'New York', country: 'United States', latitude: 40.7128, longitude: -74.0060, tzOffsetHours: -5.0, tzLabel: 'EST', ianaTz: 'America/New_York' },
    { name: 'San Jose', state: 'California', country: 'United States', latitude: 37.3382, longitude: -121.8863, tzOffsetHours: -8.0, tzLabel: 'PST', ianaTz: 'America/Los_Angeles' },
    { name: 'Singapore', state: 'Singapore', country: 'Singapore', latitude: 1.3521, longitude: 103.8198, tzOffsetHours: 8.0, tzLabel: 'SGT', ianaTz: 'Asia/Singapore' }
  ];

  const MAJOR_INDIAN_CITIES = [
    ...LOCATION_PRESETS.slice(0, 8),
    { name: 'Mangaluru', state: 'Karnataka', country: 'India', latitude: 12.9141, longitude: 74.8560, tzOffsetHours: 5.5, tzLabel: 'IST', ianaTz: 'Asia/Kolkata' },
    { name: 'Udupi', state: 'Karnataka', country: 'India', latitude: 13.3409, longitude: 74.7421, tzOffsetHours: 5.5, tzLabel: 'IST', ianaTz: 'Asia/Kolkata' },
    { name: 'Hubballi', state: 'Karnataka', country: 'India', latitude: 15.3647, longitude: 75.1240, tzOffsetHours: 5.5, tzLabel: 'IST', ianaTz: 'Asia/Kolkata' },
    { name: 'Belagavi', state: 'Karnataka', country: 'India', latitude: 15.8497, longitude: 74.4977, tzOffsetHours: 5.5, tzLabel: 'IST', ianaTz: 'Asia/Kolkata' },
    { name: 'Shivamogga', state: 'Karnataka', country: 'India', latitude: 13.9299, longitude: 75.5681, tzOffsetHours: 5.5, tzLabel: 'IST', ianaTz: 'Asia/Kolkata' },
    { name: 'Davanagere', state: 'Karnataka', country: 'India', latitude: 14.4644, longitude: 75.9218, tzOffsetHours: 5.5, tzLabel: 'IST', ianaTz: 'Asia/Kolkata' },
    { name: 'Tumakuru', state: 'Karnataka', country: 'India', latitude: 13.3379, longitude: 77.1173, tzOffsetHours: 5.5, tzLabel: 'IST', ianaTz: 'Asia/Kolkata' },
    { name: 'Kalaburagi', state: 'Karnataka', country: 'India', latitude: 17.3297, longitude: 76.8343, tzOffsetHours: 5.5, tzLabel: 'IST', ianaTz: 'Asia/Kolkata' },
    { name: 'Hassan', state: 'Karnataka', country: 'India', latitude: 13.0033, longitude: 76.1004, tzOffsetHours: 5.5, tzLabel: 'IST', ianaTz: 'Asia/Kolkata' },
    { name: 'Coimbatore', state: 'Tamil Nadu', country: 'India', latitude: 11.0168, longitude: 76.9558, tzOffsetHours: 5.5, tzLabel: 'IST', ianaTz: 'Asia/Kolkata' },
    { name: 'Madurai', state: 'Tamil Nadu', country: 'India', latitude: 9.9252, longitude: 78.1198, tzOffsetHours: 5.5, tzLabel: 'IST', ianaTz: 'Asia/Kolkata' },
    { name: 'Tiruchirappalli', state: 'Tamil Nadu', country: 'India', latitude: 10.7905, longitude: 78.7047, tzOffsetHours: 5.5, tzLabel: 'IST', ianaTz: 'Asia/Kolkata' },
    { name: 'Visakhapatnam', state: 'Andhra Pradesh', country: 'India', latitude: 17.6868, longitude: 83.2185, tzOffsetHours: 5.5, tzLabel: 'IST', ianaTz: 'Asia/Kolkata' },
    { name: 'Vijayawada', state: 'Andhra Pradesh', country: 'India', latitude: 16.5062, longitude: 80.6480, tzOffsetHours: 5.5, tzLabel: 'IST', ianaTz: 'Asia/Kolkata' },
    { name: 'Tirupati', state: 'Andhra Pradesh', country: 'India', latitude: 13.6288, longitude: 79.4192, tzOffsetHours: 5.5, tzLabel: 'IST', ianaTz: 'Asia/Kolkata' },
    { name: 'Pune', state: 'Maharashtra', country: 'India', latitude: 18.5204, longitude: 73.8567, tzOffsetHours: 5.5, tzLabel: 'IST', ianaTz: 'Asia/Kolkata' },
    { name: 'Nagpur', state: 'Maharashtra', country: 'India', latitude: 21.1458, longitude: 79.0882, tzOffsetHours: 5.5, tzLabel: 'IST', ianaTz: 'Asia/Kolkata' },
    { name: 'Nashik', state: 'Maharashtra', country: 'India', latitude: 19.9975, longitude: 73.7898, tzOffsetHours: 5.5, tzLabel: 'IST', ianaTz: 'Asia/Kolkata' },
    { name: 'Ahmedabad', state: 'Gujarat', country: 'India', latitude: 23.0225, longitude: 72.5714, tzOffsetHours: 5.5, tzLabel: 'IST', ianaTz: 'Asia/Kolkata' },
    { name: 'Surat', state: 'Gujarat', country: 'India', latitude: 21.1702, longitude: 72.8311, tzOffsetHours: 5.5, tzLabel: 'IST', ianaTz: 'Asia/Kolkata' },
    { name: 'Vadodara', state: 'Gujarat', country: 'India', latitude: 22.3072, longitude: 73.1812, tzOffsetHours: 5.5, tzLabel: 'IST', ianaTz: 'Asia/Kolkata' },
    { name: 'Jaipur', state: 'Rajasthan', country: 'India', latitude: 26.9124, longitude: 75.7873, tzOffsetHours: 5.5, tzLabel: 'IST', ianaTz: 'Asia/Kolkata' },
    { name: 'Udaipur', state: 'Rajasthan', country: 'India', latitude: 24.5854, longitude: 73.7125, tzOffsetHours: 5.5, tzLabel: 'IST', ianaTz: 'Asia/Kolkata' },
    { name: 'Jodhpur', state: 'Rajasthan', country: 'India', latitude: 26.2389, longitude: 73.0243, tzOffsetHours: 5.5, tzLabel: 'IST', ianaTz: 'Asia/Kolkata' },
    { name: 'Lucknow', state: 'Uttar Pradesh', country: 'India', latitude: 26.8467, longitude: 80.9462, tzOffsetHours: 5.5, tzLabel: 'IST', ianaTz: 'Asia/Kolkata' },
    { name: 'Kanpur', state: 'Uttar Pradesh', country: 'India', latitude: 26.4499, longitude: 80.3319, tzOffsetHours: 5.5, tzLabel: 'IST', ianaTz: 'Asia/Kolkata' },
    { name: 'Prayagraj', state: 'Uttar Pradesh', country: 'India', latitude: 25.4358, longitude: 81.8463, tzOffsetHours: 5.5, tzLabel: 'IST', ianaTz: 'Asia/Kolkata' },
    { name: 'Kochi', state: 'Kerala', country: 'India', latitude: 9.9312, longitude: 76.2673, tzOffsetHours: 5.5, tzLabel: 'IST', ianaTz: 'Asia/Kolkata' },
    { name: 'Thiruvananthapuram', state: 'Kerala', country: 'India', latitude: 8.5241, longitude: 76.9366, tzOffsetHours: 5.5, tzLabel: 'IST', ianaTz: 'Asia/Kolkata' },
    { name: 'Kozhikode', state: 'Kerala', country: 'India', latitude: 11.2588, longitude: 75.7804, tzOffsetHours: 5.5, tzLabel: 'IST', ianaTz: 'Asia/Kolkata' },
    { name: 'Bhopal', state: 'Madhya Pradesh', country: 'India', latitude: 23.2599, longitude: 77.4126, tzOffsetHours: 5.5, tzLabel: 'IST', ianaTz: 'Asia/Kolkata' },
    { name: 'Indore', state: 'Madhya Pradesh', country: 'India', latitude: 22.7196, longitude: 75.8577, tzOffsetHours: 5.5, tzLabel: 'IST', ianaTz: 'Asia/Kolkata' },
    { name: 'Ujjain', state: 'Madhya Pradesh', country: 'India', latitude: 23.1765, longitude: 75.7885, tzOffsetHours: 5.5, tzLabel: 'IST', ianaTz: 'Asia/Kolkata' },
    { name: 'Patna', state: 'Bihar', country: 'India', latitude: 25.5941, longitude: 85.1376, tzOffsetHours: 5.5, tzLabel: 'IST', ianaTz: 'Asia/Kolkata' },
    { name: 'Bhubaneswar', state: 'Odisha', country: 'India', latitude: 20.2961, longitude: 85.8245, tzOffsetHours: 5.5, tzLabel: 'IST', ianaTz: 'Asia/Kolkata' },
    { name: 'Puri', state: 'Odisha', country: 'India', latitude: 19.8135, longitude: 85.8312, tzOffsetHours: 5.5, tzLabel: 'IST', ianaTz: 'Asia/Kolkata' },
    { name: 'Chandigarh', state: 'Chandigarh', country: 'India', latitude: 30.7333, longitude: 76.7794, tzOffsetHours: 5.5, tzLabel: 'IST', ianaTz: 'Asia/Kolkata' },
    { name: 'Amritsar', state: 'Punjab', country: 'India', latitude: 31.6340, longitude: 74.8723, tzOffsetHours: 5.5, tzLabel: 'IST', ianaTz: 'Asia/Kolkata' },
    { name: 'Guwahati', state: 'Assam', country: 'India', latitude: 26.1445, longitude: 91.7362, tzOffsetHours: 5.5, tzLabel: 'IST', ianaTz: 'Asia/Kolkata' },
    { name: 'Srinagar', state: 'Jammu & Kashmir', country: 'India', latitude: 34.0837, longitude: 74.7973, tzOffsetHours: 5.5, tzLabel: 'IST', ianaTz: 'Asia/Kolkata' },
    { name: 'Panaji', state: 'Goa', country: 'India', latitude: 15.4909, longitude: 73.8278, tzOffsetHours: 5.5, tzLabel: 'IST', ianaTz: 'Asia/Kolkata' },
    ...LOCATION_PRESETS.slice(8),
    { name: 'Toronto', state: 'Ontario', country: 'Canada', latitude: 43.6532, longitude: -79.3832, tzOffsetHours: -5.0, tzLabel: 'EST', ianaTz: 'America/Toronto' },
    { name: 'Dubai', state: 'Dubai', country: 'UAE', latitude: 25.2048, longitude: 55.2708, tzOffsetHours: 4.0, tzLabel: 'GST', ianaTz: 'Asia/Dubai' },
    { name: 'Sydney', state: 'New South Wales', country: 'Australia', latitude: -33.8688, longitude: 151.2093, tzOffsetHours: 10.0, tzLabel: 'AEST', ianaTz: 'Australia/Sydney' }
  ];

  function formatCoordinates(loc) {
    const latDir = loc.latitude >= 0 ? 'N' : 'S';
    const lonDir = loc.longitude >= 0 ? 'E' : 'W';
    const tzSign = loc.tzOffsetHours >= 0 ? '+' : '';
    const tzStr = `${loc.ianaTz ? loc.ianaTz + ' · ' : ''}UTC${tzSign}${Number(loc.tzOffsetHours).toFixed(1)} ${loc.tzLabel}`;
    return `${Math.abs(loc.latitude).toFixed(4)}°${latDir}, ${Math.abs(loc.longitude).toFixed(4)}°${lonDir} (${tzStr})`;
  }

  const AyanamshaType = {
    LAHIRI: { id: 'LAHIRI', displayName: 'Lahiri (Chitra Paksha)', shortName: 'Lahiri' },
    KP: { id: 'KP', displayName: 'KP (Krishnamurti New)', shortName: 'KP' }
  };

  const Planet = {
    SUN: { id: 'SUN', displayName: 'Sun', vedicName: 'Surya', shortCode: 'Su', isNaturalMalefic: true },
    MOON: { id: 'MOON', displayName: 'Moon', vedicName: 'Chandra', shortCode: 'Mo', isNaturalMalefic: false },
    MARS: { id: 'MARS', displayName: 'Mars', vedicName: 'Mangala', shortCode: 'Ma', isNaturalMalefic: true },
    MERCURY: { id: 'MERCURY', displayName: 'Mercury', vedicName: 'Budha', shortCode: 'Me', isNaturalMalefic: false },
    JUPITER: { id: 'JUPITER', displayName: 'Jupiter', vedicName: 'Guru', shortCode: 'Ju', isNaturalMalefic: false },
    VENUS: { id: 'VENUS', displayName: 'Venus', vedicName: 'Shukra', shortCode: 'Ve', isNaturalMalefic: false },
    SATURN: { id: 'SATURN', displayName: 'Saturn', vedicName: 'Shani', shortCode: 'Sa', isNaturalMalefic: true },
    RAHU: { id: 'RAHU', displayName: 'Rahu', vedicName: 'Rahu', shortCode: 'Ra', isNaturalMalefic: true },
    KETU: { id: 'KETU', displayName: 'Ketu', vedicName: 'Ketu', shortCode: 'Ke', isNaturalMalefic: true }
  };

  const PLANET_LIST = Object.values(Planet);

  const VSOP87_DATA = {
    EARTH: {
      lTerms: [
        [
          [1.75347046, 0.0, 0.0],
          [0.03341656, 4.6692568, 6283.07585],
          [0.00034894, 4.6261, 12566.1517],
          [0.00003497, 2.7441, 5753.3849],
          [0.00003418, 2.8289, 3.5231],
          [0.00003136, 3.6277, 77713.7715],
          [0.00002676, 4.4181, 7860.4194],
          [0.00002343, 6.1352, 3930.2097],
          [0.00001324, 0.7425, 11506.7698],
          [0.00001273, 2.0371, 529.691],
          [0.00001199, 1.1096, 1577.3435],
          [0.00000990, 5.233, 5884.927],
          [0.00000902, 2.045, 26.298],
          [0.00000857, 3.508, 398.149],
          [0.00000780, 1.179, 5223.694],
          [0.00000753, 2.533, 5507.553],
          [0.00000505, 4.583, 18849.228],
          [0.00000492, 4.205, 775.523]
        ],
        [
          [6283.31966747, 0.0, 0.0],
          [0.00206059, 2.678235, 6283.07585],
          [0.00004303, 2.6351, 12566.1517],
          [0.00000425, 1.590, 3.523],
          [0.00000119, 5.796, 26.298],
          [0.00000109, 2.966, 1577.344],
          [0.00000093, 2.59, 18849.23]
        ],
        [
          [0.00052919, 0.0, 0.0],
          [0.00008720, 1.0721, 6283.0758],
          [0.00000309, 0.867, 12566.152]
        ],
        [
          [0.00000289, 5.844, 6283.076],
          [0.00000035, 0.0, 0.0]
        ]
      ],
      bTerms: [
        [
          [0.00000280, 3.199, 84334.662],
          [0.00000102, 5.422, 5507.553],
          [0.00000080, 3.88, 5223.69]
        ]
      ],
      rTerms: [
        [
          [1.00013989, 0.0, 0.0],
          [0.01670700, 3.0984635, 6283.07585],
          [0.00013956, 3.05525, 12566.1517],
          [0.00003084, 5.1985, 77713.7715],
          [0.00001628, 1.1739, 5753.3849],
          [0.00001576, 2.8469, 7860.4194],
          [0.00000925, 5.453, 11506.770],
          [0.00000542, 4.564, 3930.210],
          [0.00000472, 3.661, 5884.927],
          [0.00000346, 0.964, 5507.553]
        ],
        [
          [0.00103019, 1.10749, 6283.07585],
          [0.00001721, 1.0644, 12566.1517],
          [0.00000702, 3.142, 0.0]
        ],
        [
          [0.00004359, 5.7846, 6283.0758]
        ]
      ]
    },
    MERCURY: {
      lTerms: [
        [
          [4.40250710, 0.0, 0.0],
          [0.40989415, 1.4830203, 26087.9031416],
          [0.05046294, 4.4778549, 52175.8062831],
          [0.00855347, 1.1652032, 78263.7094247],
          [0.00165590, 4.1196917, 104351.6125663],
          [0.00034484, 0.779307, 130439.5157078],
          [0.00007522, 3.71923, 156527.4188494],
          [0.00004221, 5.98967, 26087.9031416],
          [0.00002377, 1.7875, 52175.8062831],
          [0.00001694, 0.3712, 182615.3219910],
          [0.00000798, 2.863, 26087.9031416]
        ],
        [
          [26088.1470678, 0.0, 0.0],
          [0.00112649, 3.74383, 26087.9031416],
          [0.00027932, 0.4494, 52175.8062831],
          [0.00007128, 3.409, 78263.7094247],
          [0.00001850, 0.06, 104351.6125663]
        ],
        [[0.00052988, 0.0, 0.0]]
      ],
      bTerms: [
        [
          [0.11941282, 0.4326973, 26087.9031416],
          [0.02460461, 3.3941157, 52175.8062831],
          [0.01175130, 0.0, 0.0],
          [0.00511623, 0.072448, 78263.7094247],
          [0.00112583, 3.03084, 104351.6125663],
          [0.00025818, 5.9866, 130439.5157078]
        ],
        [[0.00042646, 4.9465, 26087.9031416]]
      ],
      rTerms: [
        [
          [0.39528272, 0.0, 0.0],
          [0.07834132, 6.1923371, 26087.9031416],
          [0.00795524, 2.8979518, 52175.8062831],
          [0.00121265, 5.862958, 78263.7094247],
          [0.00021652, 2.53641, 104351.6125663],
          [0.00004224, 5.4900, 130439.5157078]
        ],
        [[0.00021614, 2.1558, 26087.9031416]]
      ]
    },
    VENUS: {
      lTerms: [
        [
          [3.17614667, 0.0, 0.0],
          [0.01353968, 5.5931332, 10213.2855462],
          [0.00089892, 5.30650, 20426.5710924],
          [0.00005477, 4.4163, 7860.41939],
          [0.00003456, 2.6996, 11790.62909],
          [0.00002372, 2.9938, 3930.20970],
          [0.00001664, 4.2502, 1577.34354],
          [0.00001438, 4.1575, 9683.59459],
          [0.00001317, 1.3496, 26.29832],
          [0.00001201, 5.1587, 10213.28555]
        ],
        [
          [10213.5294305, 0.0, 0.0],
          [0.00095708, 2.46424, 10213.2855462],
          [0.00001444, 0.095, 20426.5710924]
        ],
        [
          [0.00052988, 0.0, 0.0],
          [0.00003681, 5.654, 10213.28555]
        ]
      ],
      bTerms: [
        [
          [0.05923638, 0.2670632, 10213.2855462],
          [0.00040100, 1.84003, 0.0],
          [0.00040100, 4.28770, 20426.5710924]
        ],
        [[0.00019090, 4.922, 10213.28555]]
      ],
      rTerms: [
        [
          [0.72334821, 0.0, 0.0],
          [0.00489824, 4.0215626, 10213.2855462],
          [0.00001658, 4.9020, 20426.5710924],
          [0.00001378, 5.5651, 7860.41939],
          [0.00000838, 1.3834, 3930.20970]
        ],
        [[0.00034551, 0.8939, 10213.28555]]
      ]
    },
    MARS: {
      lTerms: [
        [
          [6.20348091, 0.0, 0.0],
          [0.18656372, 1.9102165, 3340.6124267],
          [0.01087272, 2.2485116, 6681.2248534],
          [0.00084020, 2.573556, 10021.8372801],
          [0.00019489, 5.79276, 6681.2248534],
          [0.00012791, 4.82405, 2810.92147],
          [0.00007980, 0.50603, 529.69097],
          [0.00007290, 2.9122, 13362.4497068],
          [0.00004967, 5.5338, 2281.23051],
          [0.00004228, 3.8490, 5621.84293],
          [0.00002845, 5.3895, 2942.46342],
          [0.00002454, 4.2098, 2942.46342],
          [0.00001812, 3.249, 3340.61243]
        ],
        [
          [3340.8562745, 0.0, 0.0],
          [0.00441628, 3.82994, 3340.6124267],
          [0.00048508, 4.2345, 6681.2248534],
          [0.00005609, 4.614, 10021.8372801]
        ],
        [
          [0.00052988, 0.0, 0.0],
          [0.00012749, 0.453, 3340.61243]
        ]
      ],
      bTerms: [
        [
          [0.03221562, 5.3356021, 3340.6124267],
          [0.00301753, 5.675274, 6681.2248534],
          [0.00297542, 0.0, 0.0],
          [0.00028353, 6.0138, 10021.8372801]
        ],
        [[0.00023738, 3.848, 3340.61243]]
      ],
      rTerms: [
        [
          [1.53033494, 0.0, 0.0],
          [0.14184947, 0.3389903, 3340.6124267],
          [0.00660789, 0.677671, 6681.2248534],
          [0.00046234, 1.01631, 10021.8372801],
          [0.00004386, 3.195, 2810.92147],
          [0.00003839, 1.355, 13362.4497068]
        ],
        [
          [0.00337371, 2.2610, 3340.61243],
          [0.00031015, 2.665, 6681.22485]
        ]
      ]
    },
    JUPITER: {
      lTerms: [
        [
          [0.59954650, 0.0, 0.0],
          [0.09695898, 6.0381480, 529.6909651],
          [0.00573611, 2.097785, 7.113547],
          [0.00294000, 5.792488, 1059.3819302],
          [0.00143138, 0.87800, 316.39290],
          [0.00113432, 3.63925, 632.78580],
          [0.00097538, 3.74957, 213.29910],
          [0.00062244, 0.96136, 103.09380],
          [0.00040978, 5.21796, 846.08387],
          [0.00022217, 1.6227, 426.59819],
          [0.00014074, 2.1380, 110.20735],
          [0.00013191, 5.5657, 1589.0728953],
          [0.00009062, 0.1456, 323.50645],
          [0.00007011, 4.909, 949.17767],
          [0.00006262, 2.838, 1162.47573]
        ],
        [
          [529.9348076, 0.0, 0.0],
          [0.00791859, 2.06045, 529.6909651],
          [0.00097170, 3.6797, 7.113547],
          [0.00046519, 1.7879, 1059.3819302],
          [0.00024626, 2.948, 316.39290],
          [0.00018162, 5.799, 632.78580]
        ],
        [
          [0.00053151, 0.0, 0.0],
          [0.00038354, 4.022, 529.6909651]
        ]
      ],
      bTerms: [
        [
          [0.02276926, 4.5392466, 529.6909651],
          [0.00109768, 4.29431, 1059.3819302],
          [0.00006020, 0.0, 0.0]
        ],
        [[0.00022234, 2.999, 529.6909651]]
      ],
      rTerms: [
        [
          [5.20887429, 0.0, 0.0],
          [0.25209333, 4.4672295, 529.6909651],
          [0.00610772, 4.22191, 1059.3819302],
          [0.00338225, 2.0940, 632.78580],
          [0.00201053, 5.5960, 316.39290],
          [0.00102561, 2.1381, 213.29910],
          [0.00091271, 3.6431, 846.08387],
          [0.00043202, 5.667, 103.09380],
          [0.00029747, 0.048, 426.59819],
          [0.00022558, 3.989, 1589.07290]
        ],
        [
          [0.02055436, 0.4892, 529.6909651],
          [0.00099420, 0.219, 1059.3819302]
        ]
      ]
    },
    SATURN: {
      lTerms: [
        [
          [0.87401676, 0.0, 0.0],
          [0.11107660, 5.3887312, 213.2990954],
          [0.01417946, 5.239252, 7.113547],
          [0.00383286, 4.651205, 426.5981909],
          [0.00368694, 0.72894, 316.39290],
          [0.00206010, 4.65522, 103.09380],
          [0.00192539, 3.63051, 529.69097],
          [0.00137113, 3.55359, 632.78580],
          [0.00073392, 5.0442, 206.18761],
          [0.00043949, 2.7523, 138.94375],
          [0.00033737, 2.1380, 110.20735],
          [0.00028759, 3.0772, 742.99315],
          [0.00022826, 2.570, 639.89935],
          [0.00018150, 3.922, 639.89729],
          [0.00017821, 5.323, 309.27935],
          [0.00016164, 0.251, 419.48464]
        ],
        [
          [213.5429591, 0.0, 0.0],
          [0.01476838, 1.38496, 213.2990954],
          [0.00239562, 0.5432, 7.113547],
          [0.00103399, 0.659, 426.5981909],
          [0.00059217, 2.771, 316.39290],
          [0.00029758, 0.720, 103.09380]
        ],
        [
          [0.00052599, 0.0, 0.0],
          [0.00099117, 3.597, 213.2990954]
        ]
      ],
      bTerms: [
        [
          [0.04340014, 5.1462856, 213.2990954],
          [0.00240017, 4.41709, 426.5981909],
          [0.00237000, 0.0, 0.0],
          [0.00024079, 3.225, 206.18761]
        ],
        [[0.00058011, 2.671, 213.2990954]]
      ],
      rTerms: [
        [
          [9.55758130, 0.0, 0.0],
          [0.52919002, 3.8168232, 213.2990954],
          [0.01469116, 3.08046, 426.5981909],
          [0.01083121, 5.4519, 316.39290],
          [0.00807867, 2.0947, 632.78580],
          [0.00496843, 2.0811, 529.69097],
          [0.00291660, 3.4310, 206.18761],
          [0.00181562, 3.079, 103.09380],
          [0.00060977, 2.345, 639.89729]
        ],
        [
          [0.07060917, 6.0987, 213.2990954],
          [0.00394058, 5.367, 426.5981909]
        ]
      ]
    }
  };

  const NUTATION_TERMS = [
    [0, 0, 0, 0, 1, -171996, -174.2, 92025, 8.9],
    [-2, 0, 0, 2, 2, -13187, -1.6, 5736, -3.1],
    [0, 0, 0, 2, 2, -2274, -0.2, 977, -0.5],
    [0, 0, 0, 0, 2, 2062, 0.2, -895, 0.5],
    [0, 1, 0, 0, 0, 1426, -3.4, 54, -0.1],
    [0, 0, 1, 0, 0, 712, 0.1, -7, 0],
    [-2, 1, 0, 2, 2, -517, 1.2, 224, -0.6],
    [0, 0, 0, 2, 1, -386, -0.4, 200, 0],
    [0, 0, 1, 2, 2, -301, 0, 129, -0.1],
    [-2, -1, 0, 2, 2, 217, -0.5, -95, 0.3],
    [-2, 0, 1, 0, 0, -158, 0, 0, 0],
    [-2, 0, 0, 2, 1, 129, 0.1, -70, 0],
    [0, 0, -1, 2, 2, 123, 0, -53, 0],
    [2, 0, 0, 0, 0, 63, 0, 0, 0],
    [0, 0, 1, 0, 1, 63, 0.1, -33, 0],
    [2, 0, -1, 2, 2, -59, 0, 26, 0],
    [0, 0, -1, 0, 1, -58, -0.1, 32, 0],
    [0, 0, 1, 2, 1, -51, 0, 27, 0],
    [-2, 0, 2, 0, 0, 48, 0, 0, 0],
    [0, 0, -2, 2, 1, 46, 0, -24, 0],
    [2, 0, 0, 2, 2, -38, 0, 16, 0],
    [0, 0, 2, 2, 2, -31, 0, 13, 0]
  ];

  const ELP_MOON_LON_TERMS = [
    [0, 0, 1, 0, 6288774], [2, 0, -1, 0, 1274027], [2, 0, 0, 0, 658314],
    [0, 0, 2, 0, 213618], [0, 1, 0, 0, -185116], [0, 0, 0, 2, -114332],
    [2, 0, -2, 0, 58793], [2, -1, -1, 0, 57066], [2, 0, 1, 0, 53322],
    [2, -1, 0, 0, 45758], [0, 1, -1, 0, -40923], [1, 0, 0, 0, -34720],
    [0, 1, 1, 0, -30383], [2, 0, 0, -2, 15327], [0, 0, 1, 2, -12528],
    [0, 0, 1, -2, 10980], [4, 0, -1, 0, 10675], [0, 0, 3, 0, 10034],
    [4, 0, -2, 0, 8548], [2, 1, -1, 0, -7888], [2, 1, 0, 0, -6766],
    [1, 0, -1, 0, -5163], [1, 1, 0, 0, 4987], [2, -1, 1, 0, 4036],
    [2, 0, 2, 0, 3994], [4, 0, 0, 0, 3861], [2, 0, -3, 0, 3665],
    [0, 1, -2, 0, -2689], [2, 0, -1, 2, -2602], [2, -1, -2, 0, 2390],
    [1, 0, 1, 0, -2348], [2, -2, 0, 0, 2236], [0, 1, 2, 0, -2120],
    [0, 2, 0, 0, -2069], [2, -2, -1, 0, 2048], [2, 0, 1, -2, -1773],
    [2, 0, 0, 2, -1595], [4, -1, -1, 0, 1215], [0, 0, 2, 2, -1110],
    [3, 0, -1, 0, -892], [2, 1, 1, 0, -810], [4, -1, -2, 0, 759],
    [0, 2, -1, 0, -713], [2, 2, -1, 0, -700], [2, 1, -2, 0, 691],
    [2, -1, 0, -2, 596], [4, 0, 1, 0, 549], [0, 0, 4, 0, 537],
    [4, -1, 0, 0, 520], [1, 0, -2, 0, -487], [2, 1, 0, -2, -399],
    [0, 0, 2, -2, -381], [1, 1, 1, 0, 351], [3, 0, -2, 0, -340],
    [4, 0, -3, 0, 330], [2, -1, 2, 0, 327], [0, 2, 1, 0, -323],
    [1, 1, -1, 0, 299], [2, 0, 3, 0, 294]
  ];

  function deltaTSeconds(yearDecimal) {
    if (yearDecimal >= 2005.0 && yearDecimal <= 2050.0) {
      const t = yearDecimal - 2000.0;
      return 62.92 + 0.32217 * t + 0.005589 * t * t;
    }
    if (yearDecimal >= 1986.0 && yearDecimal < 2005.0) {
      const t = yearDecimal - 2000.0;
      return 63.86 + 0.3345 * t - 0.060374 * t * t + 0.0017275 * t * t * t;
    }
    if (yearDecimal > 2050.0) {
      const u = (yearDecimal - 1820.0) / 100.0;
      return -20.0 + 32.0 * u * u - 0.5628 * (2150.0 - yearDecimal);
    }
    const u = (yearDecimal - 1820.0) / 100.0;
    return -20.0 + 32.0 * u * u;
  }

  function jdUtToJdEt(jdUt) {
    const yearDecimal = 2000.0 + (jdUt - 2451545.0) / 365.25;
    return jdUt + deltaTSeconds(yearDecimal) / 86400.0;
  }

  function computeNutation(jdEt) {
    const t = (jdEt - 2451545.0) / 36525.0;
    const t2 = t * t;
    const t3 = t2 * t;

    const d = normalize360(297.85036 + 445267.111480 * t - 0.0019142 * t2 + t3 / 189474.0);
    const m = normalize360(357.52772 + 35999.050340 * t - 0.0001603 * t2 - t3 / 300000.0);
    const mp = normalize360(134.96298 + 477198.867398 * t + 0.0086972 * t2 + t3 / 56250.0);
    const f = normalize360(93.27191 + 483202.017538 * t - 0.0036825 * t2 + t3 / 327270.0);
    const om = normalize360(125.04452 - 1934.136261 * t + 0.0020708 * t2 + t3 / 450000.0);

    let sumPsi = 0.0;
    let sumEps = 0.0;
    for (let i = 0; i < NUTATION_TERMS.length; i++) {
      const term = NUTATION_TERMS[i];
      const arg = (term[0] * d + term[1] * m + term[2] * mp + term[3] * f + term[4] * om) * DEG2RAD;
      sumPsi += (term[5] + term[6] * t) * Math.sin(arg);
      sumEps += (term[7] + term[8] * t) * Math.cos(arg);
    }

    const deltaPsiDeg = (sumPsi * 0.0001) / 3600.0;
    const deltaEpsDeg = (sumEps * 0.0001) / 3600.0;

    const u = t / 100.0;
    const eps0Sec =
      84381.448 - 4680.93 * u - 1.55 * u * u + 1999.25 * u * u * u - 51.38 * Math.pow(u, 4) - 249.67 * Math.pow(u, 5);
    const meanEpsDeg = eps0Sec / 3600.0;
    return {
      deltaPsiDeg,
      deltaEpsDeg,
      meanObliquityDeg: meanEpsDeg,
      trueObliquityDeg: meanEpsDeg + deltaEpsDeg
    };
  }

  function computeAyanamsha(jdEt, ayanamshaId, nutationPsiDeg) {
    const t = (jdEt - 2451545.0) / 36525.0;
    let meanAyanamsha;
    if (ayanamshaId === 'KP') {
      meanAyanamsha = 23.7571888889 + (5023.88475 * t + 1.11 * t * t) / 3600.0;
    } else {
      meanAyanamsha = 23.8570923333 + (5029.0966 * t + 1.11161 * t * t) / 3600.0;
    }
    return meanAyanamsha + nutationPsiDeg;
  }

  function computeMoonTropicalLongitude(jdEt, nutationPsiDeg) {
    const t = (jdEt - 2451545.0) / 36525.0;
    const t2 = t * t;
    const t3 = t2 * t;
    const t4 = t3 * t;

    const lp = normalize360(218.3164477 + 481267.88123421 * t - 0.0015786 * t2 + t3 / 538841.0 - t4 / 65194000.0);
    const d = normalize360(297.8501921 + 445267.1114034 * t - 0.0018819 * t2 + t3 / 545868.0 - t4 / 113065000.0);
    const m = normalize360(357.5291092 + 35999.0502909 * t - 0.0001536 * t2 + t3 / 24490000.0);
    const mp = normalize360(134.9633964 + 477198.8675055 * t + 0.0087414 * t2 + t3 / 69699.0 - t4 / 14712000.0);
    const f = normalize360(93.2720950 + 483202.0175233 * t - 0.0036539 * t2 - t3 / 3526000.0 + t4 / 863310000.0);

    const a1 = normalize360(119.75 + 131.849 * t) * DEG2RAD;
    const a2 = normalize360(53.09 + 479264.290 * t) * DEG2RAD;
    const e = 1.0 - 0.002516 * t - 0.0000074 * t2;

    let sumL = 0.0;
    for (let i = 0; i < ELP_MOON_LON_TERMS.length; i++) {
      const term = ELP_MOON_LON_TERMS[i];
      const absM = Math.abs(term[1]);
      let factor = 1.0;
      if (absM === 1) factor = e;
      else if (absM === 2) factor = e * e;
      const arg = (term[0] * d + term[1] * m + term[2] * mp + term[3] * f) * DEG2RAD;
      sumL += term[4] * factor * Math.sin(arg);
    }

    sumL += 3958.0 * Math.sin(a1) + 1962.0 * Math.sin((lp - f) * DEG2RAD) + 318.0 * Math.sin(a2);
    return normalize360(lp + sumL / 1000000.0 + nutationPsiDeg);
  }

  function computeMeanRahuTropicalLongitude(jdEt, nutationPsiDeg) {
    const t = (jdEt - 2451545.0) / 36525.0;
    const t2 = t * t;
    const t3 = t2 * t;
    const t4 = t3 * t;
    const omega = 125.0445479 - 1934.1362891 * t + 0.0020754 * t2 + t3 / 467441.0 - t4 / 60616000.0;
    return normalize360(omega + nutationPsiDeg);
  }

  function evalVsopSeries(tau, series) {
    let result = 0.0;
    let tauPow = 1.0;
    for (let o = 0; o < series.length; o++) {
      const orderTerms = series[o];
      let sum = 0.0;
      for (let i = 0; i < orderTerms.length; i++) {
        const term = orderTerms[i];
        sum += term[0] * Math.cos(term[1] + term[2] * tau);
      }
      result += sum * tauPow;
      tauPow *= tau;
    }
    return result;
  }

  function heliocentricCoords(jdEt, data) {
    const tau = (jdEt - 2451545.0) / 365250.0;
    return [
      evalVsopSeries(tau, data.lTerms),
      evalVsopSeries(tau, data.bTerms),
      evalVsopSeries(tau, data.rTerms)
    ];
  }

  function vsopToFk5CorrectionDeg(lonDeg, latDeg, tCenturies) {
    const lp = (lonDeg - 1.397 * tCenturies - 0.00031 * tCenturies * tCenturies) * DEG2RAD;
    return (-0.09033 + 0.03916 * (Math.cos(lp) + Math.sin(lp)) * Math.tan(latDeg * DEG2RAD)) / 3600.0;
  }

  function computePlanetarySnapshot(jdUt, ayanamshaId) {
    const jdEt = jdUtToJdEt(jdUt);
    const t = (jdEt - 2451545.0) / 36525.0;
    const nutation = computeNutation(jdEt);
    const ayanamsha = computeAyanamsha(jdEt, ayanamshaId, nutation.deltaPsiDeg);

    const [l0, b0, r0] = heliocentricCoords(jdEt, VSOP87_DATA.EARTH);
    const x0 = r0 * Math.cos(b0) * Math.cos(l0);
    const y0 = r0 * Math.cos(b0) * Math.sin(l0);
    const z0 = r0 * Math.sin(b0);

    const sunGeomLonDeg = normalize360(l0 * RAD2DEG + 180.0);
    const sunGeomLatDeg = -b0 * RAD2DEG;
    const sunFk5 = vsopToFk5CorrectionDeg(sunGeomLonDeg, sunGeomLatDeg, t);
    const sunAberrationDeg = (-20.4898 / r0) / 3600.0;
    const sunTrop = normalize360(sunGeomLonDeg + sunFk5 + sunAberrationDeg + nutation.deltaPsiDeg);

    function geocentricPlanetTrop(data) {
      let tauLight = 0.0;
      let geoLonDeg = 0.0;
      let geoLatDeg = 0.0;
      for (let iter = 0; iter < 2; iter++) {
        const [lp, bp, rp] = heliocentricCoords(jdEt - tauLight, data);
        const xp = rp * Math.cos(bp) * Math.cos(lp);
        const yp = rp * Math.cos(bp) * Math.sin(lp);
        const zp = rp * Math.sin(bp);
        const dx = xp - x0;
        const dy = yp - y0;
        const dz = zp - z0;
        const dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
        tauLight = 0.0057755183 * dist;
        geoLonDeg = normalize360(Math.atan2(dy, dx) * RAD2DEG);
        geoLatDeg = Math.atan2(dz, Math.sqrt(dx * dx + dy * dy)) * RAD2DEG;
      }
      const fk5 = vsopToFk5CorrectionDeg(geoLonDeg, geoLatDeg, t);
      const aberrDeg =
        (-20.49552 * Math.cos((sunTrop - geoLonDeg) * DEG2RAD) / Math.cos(geoLatDeg * DEG2RAD)) / 3600.0;
      return normalize360(geoLonDeg + fk5 + aberrDeg + nutation.deltaPsiDeg);
    }

    const moonTrop = computeMoonTropicalLongitude(jdEt, nutation.deltaPsiDeg);
    const mercuryTrop = geocentricPlanetTrop(VSOP87_DATA.MERCURY);
    const venusTrop = geocentricPlanetTrop(VSOP87_DATA.VENUS);
    const marsTrop = geocentricPlanetTrop(VSOP87_DATA.MARS);
    const jupiterTrop = geocentricPlanetTrop(VSOP87_DATA.JUPITER);
    const saturnTrop = geocentricPlanetTrop(VSOP87_DATA.SATURN);
    const rahuTrop = computeMeanRahuTropicalLongitude(jdEt, nutation.deltaPsiDeg);
    const ketuTrop = normalize360(rahuTrop + 180.0);

    const siderealLongitudes = {
      SUN: normalize360(sunTrop - ayanamsha),
      MOON: normalize360(moonTrop - ayanamsha),
      MARS: normalize360(marsTrop - ayanamsha),
      MERCURY: normalize360(mercuryTrop - ayanamsha),
      JUPITER: normalize360(jupiterTrop - ayanamsha),
      VENUS: normalize360(venusTrop - ayanamsha),
      SATURN: normalize360(saturnTrop - ayanamsha),
      RAHU: normalize360(rahuTrop - ayanamsha),
      KETU: normalize360(ketuTrop - ayanamsha)
    };

    return {
      jdUt,
      ayanamshaDeg: ayanamsha,
      trueObliquityDeg: nutation.trueObliquityDeg,
      nutationPsiDeg: nutation.deltaPsiDeg,
      siderealLongitudes,
      tropicalSunLon: sunTrop,
      tropicalMoonLon: moonTrop
    };
  }

  function findPlacidusHouse(lon, cuspsSidereal) {
    const p = normalize360(lon);
    for (let i = 0; i < 12; i++) {
      const start = cuspsSidereal[i];
      const end = cuspsSidereal[(i + 1) % 12];
      const span = normalize360(end - start);
      const offset = normalize360(p - start);
      if (offset < span) return i + 1;
    }
    return 1;
  }

  function computePlacidusChart(snapshot, latitudeDeg, longitudeDeg) {
    const jdUt = snapshot.jdUt;
    const tUt = (jdUt - 2451545.0) / 36525.0;

    const gmstDeg = normalize360(
      280.46061837 +
        360.98564736629 * (jdUt - 2451545.0) +
        0.000387933 * tUt * tUt -
        (tUt * tUt * tUt) / 38710000.0
    );

    const epsRad = snapshot.trueObliquityDeg * DEG2RAD;
    const cosEps = Math.cos(epsRad);
    const sinEps = Math.sin(epsRad);
    const tanEps = Math.tan(epsRad);
    const clampedLat = Math.max(-66.0, Math.min(66.0, latitudeDeg));
    const phiRad = clampedLat * DEG2RAD;
    const tanPhi = Math.tan(phiRad);

    const gastDeg = normalize360(gmstDeg + snapshot.nutationPsiDeg * cosEps);
    const ramcDeg = normalize360(gastDeg + longitudeDeg);
    const ramcRad = ramcDeg * DEG2RAD;

    const mcTrop = normalize360(Math.atan2(Math.sin(ramcRad), Math.cos(ramcRad) * cosEps) * RAD2DEG);
    const ascTrop = normalize360(
      Math.atan2(Math.cos(ramcRad), -(Math.sin(ramcRad) * cosEps + tanPhi * sinEps)) * RAD2DEG
    );

    function solvePlacidusCusp(isDiurnal, fraction, initOffsetDeg) {
      let raDeg = normalize360(ramcDeg + initOffsetDeg);
      for (let i = 0; i < 24; i++) {
        const raRad = raDeg * DEG2RAD;
        const declRad = Math.atan(Math.sin(raRad) * tanEps);
        const sinAd = Math.max(-0.999999, Math.min(0.999999, tanPhi * Math.tan(declRad)));
        const adDeg = Math.asin(sinAd) * RAD2DEG;
        raDeg = isDiurnal
          ? normalize360(ramcDeg + fraction * (90.0 + adDeg))
          : normalize360(ramcDeg + 180.0 - fraction * (90.0 - adDeg));
      }
      const finalRaRad = raDeg * DEG2RAD;
      return normalize360(Math.atan2(Math.sin(finalRaRad), Math.cos(finalRaRad) * cosEps) * RAD2DEG);
    }

    const cusp11Trop = solvePlacidusCusp(true, 1.0 / 3.0, 30.0);
    const cusp12Trop = solvePlacidusCusp(true, 2.0 / 3.0, 60.0);
    const cusp2Trop = solvePlacidusCusp(false, 2.0 / 3.0, 120.0);
    const cusp3Trop = solvePlacidusCusp(false, 1.0 / 3.0, 150.0);

    const cuspsTropical = [
      ascTrop,
      cusp2Trop,
      cusp3Trop,
      normalize360(mcTrop + 180.0),
      normalize360(cusp11Trop + 180.0),
      normalize360(cusp12Trop + 180.0),
      normalize360(ascTrop + 180.0),
      normalize360(cusp2Trop + 180.0),
      normalize360(cusp3Trop + 180.0),
      mcTrop,
      cusp11Trop,
      cusp12Trop
    ];

    const cuspsSidereal = cuspsTropical.map((c) => normalize360(c - snapshot.ayanamshaDeg));
    const planetHouses = {};
    for (let i = 0; i < PLANET_LIST.length; i++) {
      const p = PLANET_LIST[i];
      planetHouses[p.id] = findPlacidusHouse(snapshot.siderealLongitudes[p.id], cuspsSidereal);
    }

    return {
      snapshot,
      cuspsSidereal,
      cuspsTropical,
      ascendantSidereal: cuspsSidereal[0],
      mcSidereal: cuspsSidereal[9],
      planetHouses,
      cusp(houseNumber) {
        return this.cuspsSidereal[houseNumber - 1];
      }
    };
  }

  function computeSunriseSunsetLocalHours(date, location) {
    const jdNoonUt = julianDay(date.year, date.month, date.day, 12.0 - location.tzOffsetHours);
    const jdEt = jdUtToJdEt(jdNoonUt);
    const nut = computeNutation(jdEt);
    const [l0] = heliocentricCoords(jdEt, VSOP87_DATA.EARTH);
    const sunLonRad = normalize360(l0 * RAD2DEG + 180.0) * DEG2RAD;
    const epsRad = nut.trueObliquityDeg * DEG2RAD;

    const declRad = Math.asin(Math.sin(epsRad) * Math.sin(sunLonRad));
    const raDeg = normalize360(Math.atan2(Math.cos(epsRad) * Math.sin(sunLonRad), Math.cos(sunLonRad)) * RAD2DEG);

    const t = (jdEt - 2451545.0) / 36525.0;
    const meanLonSun = normalize360(280.46646 + 36000.76983 * t + 0.0003032 * t * t);
    let eotDeg = meanLonSun - 0.0057183 - raDeg + nut.deltaPsiDeg * Math.cos(epsRad);
    while (eotDeg > 180.0) eotDeg -= 360.0;
    while (eotDeg < -180.0) eotDeg += 360.0;
    const eotHours = eotDeg / 15.0;

    const phiRad = location.latitude * DEG2RAD;
    const cosH0 = (Math.sin(-0.8333 * DEG2RAD) - Math.sin(phiRad) * Math.sin(declRad)) / (Math.cos(phiRad) * Math.cos(declRad));
    const clampedCos = Math.max(-1.0, Math.min(1.0, cosH0));
    const h0Hours = (Math.acos(clampedCos) * RAD2DEG) / 15.0;

    const solarNoonLocal = 12.0 + location.tzOffsetHours - location.longitude / 15.0 - eotHours;
    return {
      sunrise: Math.max(3.0, Math.min(9.5, solarNoonLocal - h0Hours)),
      sunset: Math.max(15.0, Math.min(22.0, solarNoonLocal + h0Hours))
    };
  }

  function computeSunriseLocalHours(date, location) {
    return computeSunriseSunsetLocalHours(date, location).sunrise;
  }

  function computeSunsetLocalHours(date, location) {
    return computeSunriseSunsetLocalHours(date, location).sunset;
  }

  root.VivahaEphemeris = {
    normalize360,
    angularSeparation,
    formatDegMin,
    formatTimeMinutes,
    formatHoursToHHMM,
    formatCoordinates,
    julianDay,
    CivilDate,
    LOCATION_PRESETS,
    MAJOR_INDIAN_CITIES,
    AyanamshaType,
    Planet,
    PLANET_LIST,
    computeNutation,
    computeAyanamsha,
    computePlanetarySnapshot,
    computePlacidusChart,
    findPlacidusHouse,
    computeSunriseLocalHours,
    computeSunsetLocalHours,
    computeSunriseSunsetLocalHours
  };
})(typeof globalThis !== 'undefined' ? globalThis : window);
