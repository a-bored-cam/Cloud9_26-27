package org.firstinspires.ftc.teamcode.pedro;

import com.pedropathing.math.Pose;
import com.pedropathing.math.PoseFactory;

public class Coords {
    private static final PoseFactory factory = PoseFactory.degrees();

    /**
     * Converts standard field coordinates (0 to 141.5 in, CCW degrees)
     * into Pedro's raw localizer coordinates (-X, +Y, +heading).
     */
    public static Pose pose(double fieldX, double fieldY, double headingDeg) {
        return factory.of(-fieldX, fieldY, headingDeg);
    }

    public static double toRawX(double fieldX) {
        return -fieldX;
    }

    public static double toRawY(double fieldY) {
        return fieldY;
    }
}