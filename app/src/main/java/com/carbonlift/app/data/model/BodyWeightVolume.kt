package com.carbonlift.app.data.model

/**
 * Estimated moving share of body mass for rep-based volume, keyed by canonical
 * built-in names. No default for a whole exercise type or muscle group: the
 * catalog also contains seated machines, static holds and mobility exercises.
 *
 * Starting points for the estimates:
 * - Standard methods for estimating mechanical work, Tables 1–3 (doi:10.3389/fspor.2026.1974999).
 * - Suprak et al. (PMID 20179649), Ebben et al. (PMID 21873902) for push-up positions.
 * - Winter, Biomechanics and Motor Control of Human Movement, Table 4.1 for segment masses.
 * - Suspension loading (PMID 37738266) for near-horizontal rows.
 *
 * Percentages are rounded proxies for volume tracking. Related variants share
 * an estimate even though leverage, body proportions and support height vary.
 */
internal val bodyWeightPercentByName: Map<String, Int> = buildMap {
    fun group(percent: Int, vararg names: String) {
        for (name in names) {
            check(put(name, percent) == null) { "Duplicate body-weight estimate for $name" }
        }
    }

    // Pull-ups, chin-ups and muscle-ups, including assisted and loaded versions
    group(100,
        "Archer Pull Up", "Assisted Parallel Close Grip Pull-Up", "Assisted Standing Chin-Up",
        "Assisted Standing Pull-Up", "Biceps Narrow Pull-Ups", "Biceps Pull-Up", "Chin Up",
        "Chin Up (Assisted)", "Chin Up (Weighted)", "Chin-Ups (Narrow Parallel Grip)",
        "Close Grip Chin-Up", "Gorilla Chin", "Kipping Muscle Up", "Kipping Pull Up", "L-Pull-Up",
        "Mixed Grip Chin-Up", "Muscle Up", "Muscle-Up (On Vertical Bar)", "Negative Pull Up",
        "One Arm Chin-Up", "Pull Up", "Pull Up (Assisted)", "Pull Up (Band)", "Pull Up (Neutral Grip)",
        "Pull Up (Weighted)", "Rear Pull-Up", "Reverse Grip Pull-Up", "Ring Pull Up",
        "Rocky Pull-Up Pulldown", "Rope Climb", "Scapular Pull Ups", "Shoulder Grip Pull-Up",
        "Side-To-Side Chin", "Sternum Pull up (Gironda)", "Weighted Close Grip Chin-Up on Dip Cage",
        "Weighted Muscle Up", "Weighted Muscle Up (On Bar)", "Weighted One Hand Pull Up",
        "Wide Grip Rear Pull-Up", "Wide Pull Up",
    )

    // Unsupported dips, handstand and planche presses
    group(100,
        "Assisted Wide-Grip Chest Dip (Kneeling)", "Chest Dip", "Chest Dip (Assisted)",
        "Chest Dip (On Dip-Pull-Up Cage)", "Chest Dip (Weighted)", "Chest Dip on Straight Bar",
        "Elbow Dips", "Full Planche Push-Up", "Handstand Push Up", "Impossible Dips", "Korean Dips",
        "One Arm Dip", "Ring Dips", "Scapula Dips", "Stalder Press", "Triceps Dip",
        "Triceps Dip (Assisted)", "Triceps Dip (Weighted)", "Weighted Straight Bar Dip",
        "Weighted Triceps Dip on High Parallel Bars", "Wide-Grip Chest Dip on High Parallel Bars",
    )

    // Feet-supported dips and rows (approximate, varies with support position)
    group(70,
        "Bench Dip", "Bench Pull-Ups", "Exercise Ball Dip", "Inverted Row", "Inverted Row on Bench",
        "Inverted Row v. 2", "Inverted Row with Straps", "Reverse Dip", "Three Bench Dip",
        "Triceps Dip (Bench Leg)", "Triceps Dip (Between Benches)", "Weighted Bench Dip",
        "Weighted Three Bench Dips",
    )

    // Bent knees shorten the lever on supported dips and rows
    group(55,
        "Bench Dip (Knees Bent)", "Floor Triceps Dip", "Inverted Row Bent Knees", "Triceps Dips Floor",
    )

    // Floor push-ups and comparable near-horizontal variants
    group(72,
        "Archer Push Up", "Band Close-Grip Push-Up", "Chest Tap Push-Up (Male)", "Clap Push Ups",
        "Clock Push-Up", "Deep Push Up", "Diamond Push Up", "Drop Push Up",
        "Medicine Ball Close Grip Push Up", "Modified Hindu Push-Up (Male)", "One Arm Push Up",
        "Outside Leg Kick Push-Up", "Pike-To-Cobra Push-Up", "Plank Pushup", "Plyo Push Up", "Push Up",
        "Push Up (Weighted)", "Push Up - Close Grip", "Push Up on Bosu Ball", "Push-Up (Bosu Ball)",
        "Push-Up Close-Grip off Dumbbell", "Push-Up Inside Leg Kick", "Push-Up Medicine Ball",
        "Push-Up Plus", "Push-Up on Lower Arms", "Push-Up to Side Plank", "Raise Single Arm Push-Up",
        "Ring Push Up", "Scapula Push-Up", "Shoulder Tap Push-Up", "Spider Crawl Push Up",
        "Superman Push-Up", "Suspended Push-Up", "Wide Hand Push Up",
    )

    // Knee push-ups
    group(58,
        "Close-Grip Push-Up (On Knees)", "Kneeling Push Up", "Modified Push Up to Lower Arms",
    )

    // Incline push-ups (typical box height)
    group(50,
        "Incline Close-Grip Push-Up", "Incline Push Up Depth Jump", "Incline Push Ups",
        "Incline Push-Up (On Box)", "Incline Reverse Grip Push-Up", "Incline Scapula Push Up",
    )

    // Decline and pike push-ups
    group(74,
        "Decline Push Up", "Exercise Ball Pike Push Up", "Pike Pushup",
    )

    // Squats, including external resistance where the lifter still stands up
    group(88,
        "Barbell Bench Front Squat", "Barbell Bench Squat", "Barbell Clean-Grip Front Squat",
        "Barbell Front Chest Squat", "Barbell Full Squat (Back POV)", "Barbell Full Squat (Side POV)",
        "Barbell Full Zercher Squat", "Barbell High Bar Squat", "Barbell Jefferson Squat",
        "Barbell Low Bar Squat", "Barbell Narrow Stance Squat", "Barbell One Leg Squat",
        "Barbell Speed Squat", "Barbell Wide Squat", "Belt Squat (Machine)", "Box Squat (Barbell)",
        "Curtsey Squat", "Dumbbell Bench Squat", "Dumbbell Single Leg Squat", "Frankenstein Squat",
        "Front Squat", "Full Squat", "Goblet Squat", "Hack Squat", "Half Knee Bends (Male)",
        "Kettlebell Front Squat", "Kettlebell Goblet Squat", "Kettlebell Pistol Squat", "One Leg Squat",
        "Overhead Squat", "Pause Squat (Barbell)", "Pistol Squat", "Potty Squat", "Sissy Squat",
        "Sissy Squat (Weighted)", "Smith Chair Squat", "Smith Front Squat (Clean Grip)",
        "Smith Full Squat", "Smith Hack Squat", "Smith Low Bar Squat", "Smith Sumo Squat",
        "Squat (Band)", "Squat (Barbell)", "Squat (Bodyweight)", "Squat (Dumbbell)",
        "Squat (Smith Machine)", "Squat on Bosu Ball", "Squat to Overhead Reach",
        "Squat to Overhead Reach with Twist", "Sumo Squat", "Sumo Squat (Barbell)",
        "Sumo Squat (Dumbbell)", "Sumo Squat (Kettlebell)", "Weighted Cossack Squats (Male)",
        "Weighted Squat", "Zercher Squat",
    )

    // Split squats and lunges, using the same moving mass convention
    group(88,
        "Band One Arm Single Leg Split Squat", "Band Single Leg Split Squat", "Barbell Rear Lunge v. 2",
        "Barbell Side Split Squat", "Barbell Side Split Squat v. 2", "Barbell Split Squat v. 2",
        "Bulgarian Split Squat (Barbell)", "Bulgarian Split Squat (Dumbbell)", "Curtsy Lunge (Dumbbell)",
        "Dumbbell Contralateral Forward Lunge", "Forward Lunge (Male)", "Kettlebell Lunge Pass Through",
        "Lateral Lunge", "Lateral Squat", "Lunge", "Lunge (Barbell)", "Lunge (Dumbbell)",
        "Lunge with Twist", "Overhead Dumbbell Lunge", "Reverse Lunge", "Reverse Lunge (Barbell)",
        "Reverse Lunge (Dumbbell)", "Smith Single Leg Split Squat", "Smith Sprint Lunge",
        "Split Squat (Dumbbell)", "Split Squats", "Walking Lunge", "Walking Lunge (Dumbbell)",
        "Walking Lunge (Sandbag)", "Weighted Lunge with Swing", "Weighted Stretch Lunge",
    )

    // Step-ups and jumps that raise the whole body
    group(100,
        "Backward Jump", "Band Step-Up", "Barbell Jump Squat", "Barbell Squat Jump Step Rear Lunge",
        "Barbell Step-Up", "Bodyweight Drop Jump Squat", "Box Jump", "Dumbbell Plyo Squat",
        "Dumbbell Step Up", "Dumbbell Step-Up Lunge", "Dumbbell Step-Up Split Squat", "Forward Jump",
        "Frog Jumps", "Jump Squat", "Jump Squat v. 2", "Jumping Lunge", "Lateral Box Jump",
        "Lunge with Jump", "Semi Squat Jump (Male)", "Step Up",
    )

    // Standing calf raises (feet stay on the floor)
    group(97,
        "Band Single Leg Calf Raise", "Band Two Legs Calf Raise - (Band Under Both Legs) v. 2",
        "Barbell Floor Calf Raise", "Barbell Standing Rocking Leg Calf Raise",
        "Bodyweight Standing Calf Raise", "Cable Standing Calf Raise",
        "Cable Standing One Leg Calf Raise", "Exercise Ball on the Wall Calf Raise",
        "Exercise Ball on the Wall Calf Raise (Tennis Ball Between Ankles)",
        "Exercise Ball on the Wall Calf Raise (Tennis Ball Between Knees)", "One Leg Floor Calf Raise",
        "Single Leg Calf Raise (On a Dumbbell)", "Single Leg Standing Calf Raise",
        "Single Leg Standing Calf Raise (Barbell)", "Single Leg Standing Calf Raise (Dumbbell)",
        "Single Leg Standing Calf Raise (Machine)", "Smith One Leg Floor Calf Raise",
        "Standing Calf Raise", "Standing Calf Raise (Barbell)", "Standing Calf Raise (Dumbbell)",
        "Standing Calf Raise (Machine)", "Standing Calf Raise (On a Staircase)",
        "Standing Calf Raise (Smith)",
    )

    // Back extensions with the pelvis supported
    group(60,
        "Back Extension (Hyperextension)", "Back Extension (Weighted Hyperextension)",
        "Back Extension on Exercise Ball", "Exercise Ball Back Extension with Arms Extended",
        "Exercise Ball Back Extension with Hands Behind Head",
        "Exercise Ball Back Extension with Knees off Ground",
        "Exercise Ball Back Extension with Rotation", "Hyperextension (On Bench)", "Lower Back Curl",
        "Weighted Hyperextension (On Stability Ball)",
    )

    // Nordic and glute-ham curls with the lower legs supported
    group(88,
        "Cable Assisted Inverse Leg Curl", "Glute Ham Raise", "Inverse Leg Curl (Bench Support)",
        "Inverse Leg Curl (On Pull-Up Cable Machine)", "Nordic Hamstrings Curls",
    )

    // Hip thrusts and bridges with shoulders and feet supported
    group(44,
        "Band Hip Lift", "Barbell Glute Bridge Two Legs on Bench (Male)", "Glute Bridge",
        "Glute Bridge (Barbell)", "Glute Bridge Two Legs on Bench (Male)", "Hip Thrust",
        "Hip Thrust (Barbell)", "Hip Thrust (Dumbbell)", "Hip Thrust (Smith Machine)",
        "Pelvic Tilt into Bridge", "Single Leg Hip Thrust", "Single Leg Hip Thrust (Dumbbell)",
    )

    // Sit-ups: head, arms and trunk above the pelvis
    group(54,
        "3/4 Sit-Up", "Arms Overhead Full Sit-Up (Male)", "Band Jack Knife Sit-Up", "Band Push Sit-Up",
        "Barbell Press Sit-Up", "Decline Sit-Up", "Flexion Leg Sit Up (Bent Knee)",
        "Flexion Leg Sit Up (Straight Arm)", "Incline Twisting Sit-Up", "Janda Sit-Up", "Otis Up",
        "Sit Up", "Sit Up (Weighted)", "Sit-Up v. 2", "Sit-Up with Arms on Chest",
        "Weighted Decline Sit-Up",
    )

    // Crunches: head, arms and thorax
    group(40,
        "Cross Body Crunch", "Crunch", "Crunch (Hands Overhead)", "Crunch (On Stability Ball)",
        "Crunch (On Stability Ball, Arms Straight)", "Crunch (Weighted)", "Curl-Up", "Decline Crunch",
        "Decline Crunch (Weighted)", "Frog Crunch", "Groin Crunch", "Half Sit-Up (Male)",
        "Knee Touch Crunch", "Negative Crunch", "Oblique Crunch", "Oblique Crunch v. 2",
        "Prisoner Half Sit-Up (Male)", "Quarter Sit-Up",
        "Stability Ball Crunch (Full Range Hands Behind Head)", "Tuck Crunch",
        "Weighted Overhead Crunch (On Stability Ball)",
    )

    // Both legs: raises, reverse hypers and toes to bar
    group(33,
        "Arm Slingers Hanging Bent Knee Legs", "Arm Slingers Hanging Straight Legs",
        "Bench Hip Extension", "Bottoms-Up", "Captains Chair Straight Leg Raise",
        "Exercise Ball Prone Leg Raise", "Hanging Knee Raise", "Hanging Leg Hip Raise",
        "Hanging Leg Raise", "Hanging Oblique Knee Raise", "Hanging Pike",
        "Hanging Straight Leg Hip Raise", "Hanging Straight Leg Raise",
        "Hanging Straight Twisting Leg Hip Raise", "Incline Leg Hip Raise (Leg Straight)",
        "Knee Raise Parallel Bars", "Leg Pull in Flat Bench", "Leg Raise Parallel Bars",
        "Lying Knee Raise", "Lying Leg Raise", "Lying Leg Raise Flat Bench", "Lying Leg-Hip Raise",
        "Reverse Crunch", "Reverse Hyper Extension (On Stability Ball)", "Reverse Hyper on Flat Bench",
        "Roller Reverse Crunch", "Seated Leg Raise", "Side Hip (On Parallel Bars)",
        "Suspended Reverse Crunch", "Toes to Bar", "Twisted Leg Raise", "Twisted Leg Raise (Female)",
        "Weighted Hanging Leg-Hip Raise",
    )

    // Single-leg raises
    group(16,
        "Fire Hydrants", "Glute Kickback on Floor", "Lateral Leg Raises", "Side Bridge Hip Abduction",
        "Side Hip Abduction", "Side Lying Hip Adduction (Male)", "Straight Leg Outer Hip Abductor",
    )

    // Head and neck
    group(8,
        "Lying Neck Curls", "Lying Neck Curls (Weighted)", "Lying Neck Extension",
        "Lying Neck Extension (Weighted)",
    )

    // Donkey calf raises (hands or forearms bear part of the upper body)
    group(65,
        "Donkey Calf Raise", "One Leg Donkey Calf Raise", "Weighted Donkey Calf Raise",
    )

    // Burpees: count one rise per rep without a second credit for the push-up
    group(88,
        "Burpee", "Burpee Broad Jumps", "Burpee Over the Bar", "Dumbbell Burpee", "Jack Burpee",
    )

    // Legs and upper body moving together
    group(88,
        "Cocoons", "Jackknife Sit Up", "V Up",
    )

    // Raises with the shoulders or arms acting as the support
    group(90,
        "Dragon Flag", "Dragonfly", "Front Lever Raise", "Front Lever Reps",
    )
}
