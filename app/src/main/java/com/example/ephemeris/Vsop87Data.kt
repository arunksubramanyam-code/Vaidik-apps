package com.example.ephemeris

/**
 * Truncated VSOP87D heliocentric series (L, B, R) from Meeus Astronomical Algorithms (Appendix III)
 * for Earth, Mercury, Venus, Mars, Jupiter, and Saturn.
 * Amplitudes in radians (for L, B) and AU (for R), phases in radians, frequencies in rad/millennium.
 */
internal class VsopPlanetData(
    val lTerms: Array<Array<DoubleArray>>,
    val bTerms: Array<Array<DoubleArray>>,
    val rTerms: Array<Array<DoubleArray>>
)

internal object Vsop87Data {

    val EARTH = VsopPlanetData(
        lTerms = arrayOf(
            // L0
            arrayOf(
                doubleArrayOf(1.75347046, 0.0, 0.0),
                doubleArrayOf(0.03341656, 4.6692568, 6283.07585),
                doubleArrayOf(0.00034894, 4.6261, 12566.1517),
                doubleArrayOf(0.00003497, 2.7441, 5753.3849),
                doubleArrayOf(0.00003418, 2.8289, 3.5231),
                doubleArrayOf(0.00003136, 3.6277, 77713.7715),
                doubleArrayOf(0.00002676, 4.4181, 7860.4194),
                doubleArrayOf(0.00002343, 6.1352, 3930.2097),
                doubleArrayOf(0.00001324, 0.7425, 11506.7698),
                doubleArrayOf(0.00001273, 2.0371, 529.691),
                doubleArrayOf(0.00001199, 1.1096, 1577.3435),
                doubleArrayOf(0.00000990, 5.233, 5884.927),
                doubleArrayOf(0.00000902, 2.045, 26.298),
                doubleArrayOf(0.00000857, 3.508, 398.149),
                doubleArrayOf(0.00000780, 1.179, 5223.694),
                doubleArrayOf(0.00000753, 2.533, 5507.553),
                doubleArrayOf(0.00000505, 4.583, 18849.228),
                doubleArrayOf(0.00000492, 4.205, 775.523)
            ),
            // L1
            arrayOf(
                doubleArrayOf(6283.31966747, 0.0, 0.0),
                doubleArrayOf(0.00206059, 2.678235, 6283.07585),
                doubleArrayOf(0.00004303, 2.6351, 12566.1517),
                doubleArrayOf(0.00000425, 1.590, 3.523),
                doubleArrayOf(0.00000119, 5.796, 26.298),
                doubleArrayOf(0.00000109, 2.966, 1577.344),
                doubleArrayOf(0.00000093, 2.59, 18849.23)
            ),
            // L2
            arrayOf(
                doubleArrayOf(0.00052919, 0.0, 0.0),
                doubleArrayOf(0.00008720, 1.0721, 6283.0758),
                doubleArrayOf(0.00000309, 0.867, 12566.152)
            ),
            // L3
            arrayOf(
                doubleArrayOf(0.00000289, 5.844, 6283.076),
                doubleArrayOf(0.00000035, 0.0, 0.0)
            )
        ),
        bTerms = arrayOf(
            arrayOf(
                doubleArrayOf(0.00000280, 3.199, 84334.662),
                doubleArrayOf(0.00000102, 5.422, 5507.553),
                doubleArrayOf(0.00000080, 3.88, 5223.69)
            )
        ),
        rTerms = arrayOf(
            // R0
            arrayOf(
                doubleArrayOf(1.00013989, 0.0, 0.0),
                doubleArrayOf(0.01670700, 3.0984635, 6283.07585),
                doubleArrayOf(0.00013956, 3.05525, 12566.1517),
                doubleArrayOf(0.00003084, 5.1985, 77713.7715),
                doubleArrayOf(0.00001628, 1.1739, 5753.3849),
                doubleArrayOf(0.00001576, 2.8469, 7860.4194),
                doubleArrayOf(0.00000925, 5.453, 11506.770),
                doubleArrayOf(0.00000542, 4.564, 3930.210),
                doubleArrayOf(0.00000472, 3.661, 5884.927),
                doubleArrayOf(0.00000346, 0.964, 5507.553)
            ),
            // R1
            arrayOf(
                doubleArrayOf(0.00103019, 1.10749, 6283.07585),
                doubleArrayOf(0.00001721, 1.0644, 12566.1517),
                doubleArrayOf(0.00000702, 3.142, 0.0)
            ),
            // R2
            arrayOf(
                doubleArrayOf(0.00004359, 5.7846, 6283.0758)
            )
        )
    )

    val MERCURY = VsopPlanetData(
        lTerms = arrayOf(
            arrayOf(
                doubleArrayOf(4.40250710, 0.0, 0.0),
                doubleArrayOf(0.40989415, 1.4830203, 26087.9031416),
                doubleArrayOf(0.05046294, 4.4778549, 52175.8062831),
                doubleArrayOf(0.00855347, 1.1652032, 78263.7094247),
                doubleArrayOf(0.00165590, 4.1196917, 104351.6125663),
                doubleArrayOf(0.00034484, 0.779307, 130439.5157078),
                doubleArrayOf(0.00007522, 3.71923, 156527.4188494),
                doubleArrayOf(0.00004221, 5.98967, 26087.9031416),
                doubleArrayOf(0.00002377, 1.7875, 52175.8062831),
                doubleArrayOf(0.00001694, 0.3712, 182615.3219910),
                doubleArrayOf(0.00000798, 2.863, 26087.9031416)
            ),
            arrayOf(
                doubleArrayOf(26088.1470678, 0.0, 0.0),
                doubleArrayOf(0.00112649, 3.74383, 26087.9031416),
                doubleArrayOf(0.00027932, 0.4494, 52175.8062831),
                doubleArrayOf(0.00007128, 3.409, 78263.7094247),
                doubleArrayOf(0.00001850, 0.06, 104351.6125663)
            ),
            arrayOf(
                doubleArrayOf(0.00052988, 0.0, 0.0)
            )
        ),
        bTerms = arrayOf(
            arrayOf(
                doubleArrayOf(0.11941282, 0.4326973, 26087.9031416),
                doubleArrayOf(0.02460461, 3.3941157, 52175.8062831),
                doubleArrayOf(0.01175130, 0.0, 0.0),
                doubleArrayOf(0.00511623, 0.072448, 78263.7094247),
                doubleArrayOf(0.00112583, 3.03084, 104351.6125663),
                doubleArrayOf(0.00025818, 5.9866, 130439.5157078)
            ),
            arrayOf(
                doubleArrayOf(0.00042646, 4.9465, 26087.9031416)
            )
        ),
        rTerms = arrayOf(
            arrayOf(
                doubleArrayOf(0.39528272, 0.0, 0.0),
                doubleArrayOf(0.07834132, 6.1923371, 26087.9031416),
                doubleArrayOf(0.00795524, 2.8979518, 52175.8062831),
                doubleArrayOf(0.00121265, 5.862958, 78263.7094247),
                doubleArrayOf(0.00021652, 2.53641, 104351.6125663),
                doubleArrayOf(0.00004224, 5.4900, 130439.5157078)
            ),
            arrayOf(
                doubleArrayOf(0.00021614, 2.1558, 26087.9031416)
            )
        )
    )

    val VENUS = VsopPlanetData(
        lTerms = arrayOf(
            arrayOf(
                doubleArrayOf(3.17614667, 0.0, 0.0),
                doubleArrayOf(0.01353968, 5.5931332, 10213.2855462),
                doubleArrayOf(0.00089892, 5.30650, 20426.5710924),
                doubleArrayOf(0.00005477, 4.4163, 7860.41939),
                doubleArrayOf(0.00003456, 2.6996, 11790.62909),
                doubleArrayOf(0.00002372, 2.9938, 3930.20970),
                doubleArrayOf(0.00001664, 4.2502, 1577.34354),
                doubleArrayOf(0.00001438, 4.1575, 9683.59459),
                doubleArrayOf(0.00001317, 1.3496, 26.29832),
                doubleArrayOf(0.00001201, 5.1587, 10213.28555)
            ),
            arrayOf(
                doubleArrayOf(10213.5294305, 0.0, 0.0),
                doubleArrayOf(0.00095708, 2.46424, 10213.2855462),
                doubleArrayOf(0.00001444, 0.095, 20426.5710924)
            ),
            arrayOf(
                doubleArrayOf(0.00052988, 0.0, 0.0),
                doubleArrayOf(0.00003681, 5.654, 10213.28555)
            )
        ),
        bTerms = arrayOf(
            arrayOf(
                doubleArrayOf(0.05923638, 0.2670632, 10213.2855462),
                doubleArrayOf(0.00040100, 1.84003, 0.0),
                doubleArrayOf(0.00040100, 4.28770, 20426.5710924)
            ),
            arrayOf(
                doubleArrayOf(0.00019090, 4.922, 10213.28555)
            )
        ),
        rTerms = arrayOf(
            arrayOf(
                doubleArrayOf(0.72334821, 0.0, 0.0),
                doubleArrayOf(0.00489824, 4.0215626, 10213.2855462),
                doubleArrayOf(0.00001658, 4.9020, 20426.5710924),
                doubleArrayOf(0.00001378, 5.5651, 7860.41939),
                doubleArrayOf(0.00000838, 1.3834, 3930.20970)
            ),
            arrayOf(
                doubleArrayOf(0.00034551, 0.8939, 10213.28555)
            )
        )
    )

    val MARS = VsopPlanetData(
        lTerms = arrayOf(
            arrayOf(
                doubleArrayOf(6.20348091, 0.0, 0.0),
                doubleArrayOf(0.18656372, 1.9102165, 3340.6124267),
                doubleArrayOf(0.01087272, 2.2485116, 6681.2248534),
                doubleArrayOf(0.00084020, 2.573556, 10021.8372801),
                doubleArrayOf(0.00019489, 5.79276, 6681.2248534),
                doubleArrayOf(0.00012791, 4.82405, 2810.92147),
                doubleArrayOf(0.00007980, 0.50603, 529.69097),
                doubleArrayOf(0.00007290, 2.9122, 13362.4497068),
                doubleArrayOf(0.00004967, 5.5338, 2281.23051),
                doubleArrayOf(0.00004228, 3.8490, 5621.84293),
                doubleArrayOf(0.00002845, 5.3895, 2942.46342),
                doubleArrayOf(0.00002454, 4.2098, 2942.46342),
                doubleArrayOf(0.00001812, 3.249, 3340.61243)
            ),
            arrayOf(
                doubleArrayOf(3340.8562745, 0.0, 0.0),
                doubleArrayOf(0.00441628, 3.82994, 3340.6124267),
                doubleArrayOf(0.00048508, 4.2345, 6681.2248534),
                doubleArrayOf(0.00005609, 4.614, 10021.8372801)
            ),
            arrayOf(
                doubleArrayOf(0.00052988, 0.0, 0.0),
                doubleArrayOf(0.00012749, 0.453, 3340.61243)
            )
        ),
        bTerms = arrayOf(
            arrayOf(
                doubleArrayOf(0.03221562, 5.3356021, 3340.6124267),
                doubleArrayOf(0.00301753, 5.675274, 6681.2248534),
                doubleArrayOf(0.00297542, 0.0, 0.0),
                doubleArrayOf(0.00028353, 6.0138, 10021.8372801)
            ),
            arrayOf(
                doubleArrayOf(0.00023738, 3.848, 3340.61243)
            )
        ),
        rTerms = arrayOf(
            arrayOf(
                doubleArrayOf(1.53033494, 0.0, 0.0),
                doubleArrayOf(0.14184947, 0.3389903, 3340.6124267),
                doubleArrayOf(0.00660789, 0.677671, 6681.2248534),
                doubleArrayOf(0.00046234, 1.01631, 10021.8372801),
                doubleArrayOf(0.00004386, 3.195, 2810.92147),
                doubleArrayOf(0.00003839, 1.355, 13362.4497068)
            ),
            arrayOf(
                doubleArrayOf(0.00337371, 2.2610, 3340.61243),
                doubleArrayOf(0.00031015, 2.665, 6681.22485)
            )
        )
    )

    val JUPITER = VsopPlanetData(
        lTerms = arrayOf(
            arrayOf(
                doubleArrayOf(0.59954650, 0.0, 0.0),
                doubleArrayOf(0.09695898, 6.0381480, 529.6909651),
                doubleArrayOf(0.00573611, 2.097785, 7.113547),
                doubleArrayOf(0.00294000, 5.792488, 1059.3819302),
                doubleArrayOf(0.00143138, 0.87800, 316.39290),
                doubleArrayOf(0.00113432, 3.63925, 632.78580),
                doubleArrayOf(0.00097538, 3.74957, 213.29910),
                doubleArrayOf(0.00062244, 0.96136, 103.09380),
                doubleArrayOf(0.00040978, 5.21796, 846.08387),
                doubleArrayOf(0.00022217, 1.6227, 426.59819),
                doubleArrayOf(0.00014074, 2.1380, 110.20735),
                doubleArrayOf(0.00013191, 5.5657, 1589.0728953),
                doubleArrayOf(0.00009062, 0.1456, 323.50645),
                doubleArrayOf(0.00007011, 4.909, 949.17767),
                doubleArrayOf(0.00006262, 2.838, 1162.47573)
            ),
            arrayOf(
                doubleArrayOf(529.9348076, 0.0, 0.0),
                doubleArrayOf(0.00791859, 2.06045, 529.6909651),
                doubleArrayOf(0.00097170, 3.6797, 7.113547),
                doubleArrayOf(0.00046519, 1.7879, 1059.3819302),
                doubleArrayOf(0.00024626, 2.948, 316.39290),
                doubleArrayOf(0.00018162, 5.799, 632.78580)
            ),
            arrayOf(
                doubleArrayOf(0.00053151, 0.0, 0.0),
                doubleArrayOf(0.00038354, 4.022, 529.6909651)
            )
        ),
        bTerms = arrayOf(
            arrayOf(
                doubleArrayOf(0.02276926, 4.5392466, 529.6909651),
                doubleArrayOf(0.00109768, 4.29431, 1059.3819302),
                doubleArrayOf(0.00006020, 0.0, 0.0)
            ),
            arrayOf(
                doubleArrayOf(0.00022234, 2.999, 529.6909651)
            )
        ),
        rTerms = arrayOf(
            arrayOf(
                doubleArrayOf(5.20887429, 0.0, 0.0),
                doubleArrayOf(0.25209333, 4.4672295, 529.6909651),
                doubleArrayOf(0.00610772, 4.22191, 1059.3819302),
                doubleArrayOf(0.00338225, 2.0940, 632.78580),
                doubleArrayOf(0.00201053, 5.5960, 316.39290),
                doubleArrayOf(0.00102561, 2.1381, 213.29910),
                doubleArrayOf(0.00091271, 3.6431, 846.08387),
                doubleArrayOf(0.00043202, 5.667, 103.09380),
                doubleArrayOf(0.00029747, 0.048, 426.59819),
                doubleArrayOf(0.00022558, 3.989, 1589.07290)
            ),
            arrayOf(
                doubleArrayOf(0.02055436, 0.4892, 529.6909651),
                doubleArrayOf(0.00099420, 0.219, 1059.3819302)
            )
        )
    )

    val SATURN = VsopPlanetData(
        lTerms = arrayOf(
            arrayOf(
                doubleArrayOf(0.87401676, 0.0, 0.0),
                doubleArrayOf(0.11107660, 5.3887312, 213.2990954),
                doubleArrayOf(0.01417946, 5.239252, 7.113547),
                doubleArrayOf(0.00383286, 4.651205, 426.5981909),
                doubleArrayOf(0.00368694, 0.72894, 316.39290),
                doubleArrayOf(0.00206010, 4.65522, 103.09380),
                doubleArrayOf(0.00192539, 3.63051, 529.69097),
                doubleArrayOf(0.00137113, 3.55359, 632.78580),
                doubleArrayOf(0.00073392, 5.0442, 206.18761),
                doubleArrayOf(0.00043949, 2.7523, 138.94375),
                doubleArrayOf(0.00033737, 2.1380, 110.20735),
                doubleArrayOf(0.00028759, 3.0772, 742.99315),
                doubleArrayOf(0.00022826, 2.570, 639.89935),
                doubleArrayOf(0.00018150, 3.922, 639.89729),
                doubleArrayOf(0.00017821, 5.323, 309.27935),
                doubleArrayOf(0.00016164, 0.251, 419.48464)
            ),
            arrayOf(
                doubleArrayOf(213.5429591, 0.0, 0.0),
                doubleArrayOf(0.01476838, 1.38496, 213.2990954),
                doubleArrayOf(0.00239562, 0.5432, 7.113547),
                doubleArrayOf(0.00103399, 0.659, 426.5981909),
                doubleArrayOf(0.00059217, 2.771, 316.39290),
                doubleArrayOf(0.00029758, 0.720, 103.09380)
            ),
            arrayOf(
                doubleArrayOf(0.00052599, 0.0, 0.0),
                doubleArrayOf(0.00099117, 3.597, 213.2990954)
            )
        ),
        bTerms = arrayOf(
            arrayOf(
                doubleArrayOf(0.04340014, 5.1462856, 213.2990954),
                doubleArrayOf(0.00240017, 4.41709, 426.5981909),
                doubleArrayOf(0.00237000, 0.0, 0.0),
                doubleArrayOf(0.00024079, 3.225, 206.18761)
            ),
            arrayOf(
                doubleArrayOf(0.00058011, 2.671, 213.2990954)
            )
        ),
        rTerms = arrayOf(
            arrayOf(
                doubleArrayOf(9.55758130, 0.0, 0.0),
                doubleArrayOf(0.52919002, 3.8168232, 213.2990954),
                doubleArrayOf(0.01469116, 3.08046, 426.5981909),
                doubleArrayOf(0.01083121, 5.4519, 316.39290),
                doubleArrayOf(0.00807867, 2.0947, 632.78580),
                doubleArrayOf(0.00496843, 2.0811, 529.69097),
                doubleArrayOf(0.00291660, 3.4310, 206.18761),
                doubleArrayOf(0.00181562, 3.079, 103.09380),
                doubleArrayOf(0.00060977, 2.345, 639.89729)
            ),
            arrayOf(
                doubleArrayOf(0.07060917, 6.0987, 213.2990954),
                doubleArrayOf(0.00394058, 5.367, 426.5981909)
            )
        )
    )
}
