package org.firstinspires.ftc.teamcode;

import java.util.Arrays;
import java.util.List;

import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.hardware.Gamepad;
import com.qualcomm.robotcore.hardware.VoltageSensor;
import com.pedropathing.follower.Follower;
import com.qualcomm.robotcore.eventloop.opmode.OpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;

import org.firstinspires.ftc.robotcore.external.Telemetry.DisplayFormat;
import org.firstinspires.ftc.robotcore.external.navigation.AngleUnit;
import org.firstinspires.ftc.teamcode.pedro.Constants;

import org.firstinspires.ftc.teamcode.pedro.Coords;

import com.pedropathing.drivetrain.DrivePowers;
import com.pedropathing.follower.ManualDrive;
import com.pedropathing.math.Pose;

import com.qualcomm.hardware.limelightvision.LLResult;
import com.qualcomm.hardware.limelightvision.LLResultTypes;
import com.qualcomm.hardware.limelightvision.Limelight3A;

import com.qualcomm.robotcore.hardware.VoltageSensor;

@TeleOp(name = "TeleOp")
public class BaseTeleOp extends OpMode {

    private Follower follower;
    private DcMotor intake;
    private DcMotorEx flywheel;

    private Limelight3A limelight;

    private final double LIMELIGHT_PITCH_DEG = 42;
    private final double LIMELIGHT_HEIGHT_IN = 14.5;

    // used to see if a button has JUST BEEN pressed, mainly for toggling things like flywheel or slowmode
    private Gamepad prevGamepad1 = new Gamepad();
    private Gamepad prevGamepad2 = new Gamepad();

    private VoltageSensor voltageSensor;

    private double flywheelTargetVelocity       = 1350.0;
    private double flywheelVelocity             = 0.0;
    // the limits on flywheel power that gamepad 2 can change
    private final double FLYWHEEL_MAX_VELOCITY  = 1500.0;
    private final double FLYWHEEL_MIN_VELOCITY  = 1000.0;
    // the increments that gamepad 2 can change flywheel by
    private final double FLYWHEEL_INCREMENT     = 25.0;

    // power constant to movement/turning in slowmode
    private final double SLOWMODE_POWER         = 0.5;

    // game state stuff:
    int team = 0; // 0: undeclared; 1: red team; 2: blue team
    boolean rightHiveUp = true; // the hives both start with right side up

    boolean slowmodeOn = false;
    // changes to SLOWMODE_POWER when slowmode is on
    double inputMultiplier = 1.0;

    // purely dictated by user input, determines if flywheel is running
    boolean flywheelRunning = false;
    // true when flywheel is within 20 ticks/sec of target, and it isn't decreasing
    boolean flywheelReady = false;
    // true when flywheel has JUST BEEN turned off, then goes to false when flywheel is about half of target velocity
    boolean flywheelDecreasing = false;

    // autoaim mode - 0: not autoaiming, 1: OD autoaim, 2: LL autoaim
    int autoaimStatus = 0;

    double timeSinceLastShot = 0.0;

    // heading-aware field coordinate tracking (corrects inverted local forward pod at all angles)
    private double prevRawX = 0.0;
    private double prevRawY = 0.0;
    private double fieldX = 0.0;
    private double fieldY = 0.0;

    @Override
    public void init() {
        follower = Constants.create(hardwareMap);
        follower.update();
        prevRawX = follower.pose().x();
        prevRawY = follower.pose().y();
        fieldX = 0.0;
        fieldY = 0.0;

        intake = hardwareMap.get(DcMotor.class, "intake");

        flywheel = hardwareMap.get(DcMotorEx.class, "flywheel");
        flywheel.setMode(DcMotor.RunMode.STOP_AND_RESET_ENCODER);
        flywheel.setMode(DcMotor.RunMode.RUN_USING_ENCODER);
        flywheel.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.FLOAT);

        flywheelRunning = false;

        limelight = hardwareMap.get(Limelight3A.class, "limelight");
        limelight.setPollRateHz(100);
        limelight.pipelineSwitch(0);
        limelight.start();

        voltageSensor = hardwareMap.get(VoltageSensor.class, "Control Hub");

        // gamepad roles:
        //      1 (yellow): main driver, controls movement + intake/shooting
        //      2 (blue):   secondary driver, controls flywheel power + a few other things
        gamepad1.setLedColor(255.0, 210.0, 0.0, Gamepad.LED_DURATION_CONTINUOUS);
        gamepad2.setLedColor(0.0, 0.0, 255.0, Gamepad.LED_DURATION_CONTINUOUS);
    }

    @Override
    public void start(){
        follower.setPose(OpModeStorage.autonomousEndPose);
        follower.update();
    }

    @Override
    public void loop() {

        // if (team == 0) {
        //     telemetry.addLine("DECLARE A TEAM BEFORE DRIVING");
        //     telemetry.addLine("    RED  - left bumper");
        //     telemetry.addLine("    BLUE - right bumper");

        //     if (gamepad1.left_bumper || gamepad2.left_bumper) {
        //         team = 1;
        //         if (gamepad1.left_bumper) gamepad1.rumble(200);
        //         if (gamepad2.left_bumper) gamepad2.rumble(200);

        //         follower.update();
        //         prevRawX = follower.pose().x();
        //         prevRawY = follower.pose().y();
        //         follower.hold(follower.pose());
        //     }
        //     else if (gamepad1.right_bumper || gamepad2.right_bumper) {
        //         team = 2;
        //         if (gamepad1.right_bumper) gamepad1.rumble(200);
        //         if (gamepad2.right_bumper) gamepad2.rumble(200);

        //         follower.update();
        //         prevRawX = follower.pose().x();
        //         prevRawY = follower.pose().y();
        //         follower.hold(follower.pose());
        //     }
        // }

        {

            // either driver hitting options resets heading for pedro ("zeros" the robot)
            if (gamepad1.options || gamepad2.options) {
                follower.setHeading(0);
                follower.update();
                prevRawX = follower.pose().x();
                prevRawY = follower.pose().y();
                follower.hold(follower.pose());

                if (gamepad1.options) gamepad1.rumble(200);
                if (gamepad2.options) gamepad2.rumble(200);
            }

            // STALE reset heading and position (coordinates offset by 9 in each to make it the robot's center)
            // if (gamepad1.share || gamepad2.share) {
            //     follower.setHeading(0.0);
            //     follower.setX(-9.0);
            //     follower.setY(141.5 - 9.0);
            //     follower.update();
            //     prevRawX = follower.pose().x();
            //     prevRawY = follower.pose().y();
            //     fieldX = 9.0;
            //     fieldY = 141.5 - 9.0;
            //     follower.hold(follower.pose());
            //     if (gamepad1.share) gamepad1.rumble(200);
            //     if (gamepad2.share) gamepad2.rumble(200);
            // }
            
            // RE-LOCALIZING ROBOT IN CORNER
            if (gamepad1.dpad_right || gamepad1.dpad_left) {
                if (team == 1)  { // red team
                    follower.setHeading(0.0); // always forwards
                    follower.setX(-9.0); // assume we're on red side
                    fieldX = 9.0;
                    if (gamepad1.dpad_right) { // right corner, set to (9, 9)
                        follower.setY(9.0);
                        fieldY = 9.0;
                    } else { // left corner, set to (9, 141.5 - 9)
                        follower.setY(141.5 - 9.0);
                        fieldY = 141.5 - 9.0;
                    }
                    follower.update();
                    prevRawX = follower.pose().x();
                    prevRawY = follower.pose().y();
                    follower.hold(follower.pose());
                } else if (team == 2) { // blue team
                    follower.setHeading(180.0); // forwards from blue driver POV
                    follower.setX(-141.5 + 9.0); // assume we're on blue side
                    fieldX = 141.5 - 9.0;
                    if (gamepad1.dpad_right) { // right corner, set to (141.5 - 9, 141.5 - 9)
                        follower.setY(141.5 - 9.0);
                        fieldY = 141.5 - 9.0;
                    } else { // left corner, set to (141.5 - 9, 9)
                        follower.setY(9.0);
                        fieldY = 9.0;
                    }
                    follower.update();
                    prevRawX = follower.pose().x();
                    prevRawY = follower.pose().y();
                    follower.hold(follower.pose());
                }
            }


            // 2nd driver in charge of which hive is up
            if (gamepad2.right_trigger_pressed) {
                rightHiveUp = true;
                gamepad2.rumble(0.0, 1.0, 100);
            }
            else if (gamepad2.left_trigger_pressed) {
                rightHiveUp = false;
                gamepad2.rumble(1.0, 0.0, 100);
            }

            //#region INTAKE

            // if either driver wants to back intake, that takes priority
            if (gamepad1.left_bumper || gamepad2.left_bumper) {
                intake.setPower(1.0);
            }
            // normal intake use, only turns intake on
            else if (gamepad1.left_trigger_pressed) {
                intake.setPower(-1.0);
            } else {
                intake.setPower(0.0);
            }

            //#endregion

            //#region FIELD COORDINATE UPDATE
            Pose robotPose = follower.pose();
            double rawX = robotPose.x();
            double rawY = robotPose.y();
            double currentHeadingRad = robotPose.heading();

            // 1. Delta in Pinpoint's raw frame
            double dRawX = rawX - prevRawX;
            double dRawY = rawY - prevRawY;
            prevRawX = rawX;
            prevRawY = rawY;

            // 2. Un-rotate delta back into robot's local pod frame
            double cos = Math.cos(currentHeadingRad);
            double sin = Math.sin(currentHeadingRad);
            double dxLocal =  dRawX * cos + dRawY * sin;
            double dyLocal = -dRawX * sin + dRawY * cos;

            // 3. Invert only the local forward (X) pod; local strafe (Y) pod is already correct
            double dxTrue = -dxLocal;
            double dyTrue =  dyLocal;

            // 4. Rotate corrected local movement back into true field coordinates
            fieldX += dxTrue * cos - dyTrue * sin;
            fieldY += dxTrue * sin + dyTrue * cos;
            //#endregion

            // slowmode toggle (evaluated before turn/translation so both use the same multiplier)
            if (gamepad1.triangle && !prevGamepad1.triangle) {
                slowmodeOn = !slowmodeOn;
                gamepad1.rumble(200);
            }
            inputMultiplier = slowmodeOn ? SLOWMODE_POWER : 1.0;

            //#region AUTOAIM
            List<Integer> targetIds = Arrays.asList(0, 0, 0, 0);
            double targetFieldX = 0.0;
            double targetFieldY = 0.0;
            if (team == 1) { // red team
                if (rightHiveUp) {
                    targetIds = Arrays.asList(34, 35, 36, 37);
                    targetFieldX = 57.913;
                    targetFieldY = 51.378;
                }
                else {
                    targetIds = Arrays.asList(30, 31, 32, 33);
                    targetFieldX = 57.913;
                    targetFieldY = 90.122;
                }
            }
            else if (team == 2) { // blue team
                if (rightHiveUp) {
                    targetIds = Arrays.asList(42, 43, 44, 45);
                    targetFieldX = 83.387;
                    targetFieldY = 90.122;
                }
                else {
                    targetIds = Arrays.asList(38, 39, 40, 41);
                    targetFieldX = 83.387;
                    targetFieldY = 51.378;
                }
            }

            double aimTx = 0.0;
            double aimTy = 0.0;
            double autoaimTurn = 0.0;
            double distToHive = 50.0;
            int numTagsVisible = 0;

            LLResult result = limelight.getLatestResult();
            if (result != null && result.isValid()) {
                double weightedTx = 0.0;
                double weightedTy = 0.0;
                double totalWeight = 0.0;

                for (LLResultTypes.FiducialResult tag : result.getFiducialResults()) {
                    int id = tag.getFiducialId();
                    if (!targetIds.contains(id)) {
                        continue;
                    }
                    double tx = tag.getTargetXDegrees();
                    double ty = tag.getTargetYDegrees();
                    double ta = tag.getTargetArea();

                    weightedTx += tx * ta;
                    weightedTy += ty * ta;
                    totalWeight += ta;
                    numTagsVisible++;
                }

                // telemetry.addData("num tags in sight", numTagsVisible);

                if (totalWeight > 0) {
                    aimTx = weightedTx / totalWeight;
                    aimTy = weightedTy / totalWeight;
                }

            } else {
                // telemetry.addData("Limelight", "No Targets");
            }

            double targetHeading = 0.0;
            double turn = gamepad1.right_stick_x * inputMultiplier;

            if (gamepad1.right_trigger_pressed) {
                if (numTagsVisible >= 2) { // LIMELIGHT AUTOAIM
                    autoaimStatus = 2;

                    if (Math.abs(aimTx) > 2) { // TODO check this  -------------------------------------------------------------------------------------------------------------------
                        autoaimTurn = aimTx * 0.02;
                        autoaimTurn = Math.max(-1.0, Math.min(1.0, autoaimTurn));
                        turn = autoaimTurn;
                    } else {
                        turn = 0;
                    }

                    // telemetry.addData("LL Autoaim Turn", turn);

                    slowmodeOn = true;
                }
                else { // ODOMETRY AUTOAIM
                    autoaimStatus = 1;

                    targetHeading = Math.toDegrees(Math.atan2(targetFieldY - fieldY, targetFieldX - fieldX)) + 180;
                    double headingError = AngleUnit.normalizeDegrees(targetHeading - Math.toDegrees(currentHeadingRad));

                    double odTurn = (Math.abs(headingError) < 1.5) ? 0 : -headingError * 0.02;
                    odTurn = Math.max(-1.0, Math.min(1.0, odTurn));
                    if (Math.abs(headingError) < 1.5) {
                        odTurn = 0.0;
                    }
                    turn = odTurn;

                    // telemetry.addData("OD Autoaim Target", targetHeading);
                    // telemetry.addData("OD Autoaim Error", headingError);
                    // telemetry.addData("OD Autoaim Turn", turn);
                }

                distToHive = Math.sqrt(Math.pow(targetFieldY - fieldY, 2) + Math.pow(targetFieldX - fieldX, 2));

                boolean inShootingArea = (distToHive > 1.5 * 12) && (distToHive < 4.5 * 12);

                boolean shootingAngleOk = Math.abs(Math.toDegrees(Math.atan2(targetFieldY - fieldY, targetFieldX - fieldX))) < 50.0; // CHECK THIS (and below) ---------------------------------

                if (Math.abs(turn) < .06 && flywheelReady && inShootingArea && shootingAngleOk) {
                    
                }

            }

            //#endregion

            //#region FLYWHEEL

            // flywheel toggle
            if ((gamepad1.square && !prevGamepad1.square) || (gamepad2.square && !prevGamepad2.square)) {
                flywheelRunning = !flywheelRunning;

                if (!flywheelRunning) {
                    flywheelReady = false;
                    flywheelDecreasing = true;
                }
            }

            // slow reverse flywheel (hold)
            if (gamepad2.cross) {
                flywheel.setVelocity(-500);
            }
            // fast reverse flywheel (hold)
            else if (gamepad2.triangle) {
                flywheel.setVelocity(-1500);
            }
            // normal flywheel toggle
            else if (flywheelRunning) {
                flywheel.setVelocity(flywheelTargetVelocity);
            }
            else {
                flywheel.setVelocity(0.0);
            }

            // FLYWHEEL SYSTEM LOGIC
            if (gamepad2.dpad_up && !prevGamepad2.dpad_up && flywheelTargetVelocity < FLYWHEEL_MAX_VELOCITY) {
                flywheelTargetVelocity += FLYWHEEL_INCREMENT;
            }
            if (gamepad2.dpad_down && !prevGamepad2.dpad_down && flywheelTargetVelocity > FLYWHEEL_MIN_VELOCITY) {
                flywheelTargetVelocity -= FLYWHEEL_INCREMENT;
            }

            if (!flywheelReady && !flywheelDecreasing && Math.abs(flywheelVelocity - flywheelTargetVelocity) < 20) {
                flywheelReady = true;
                gamepad1.rumble(200);
                gamepad2.rumble(200);
            }
            if (flywheelDecreasing && Math.abs(flywheelVelocity - (flywheelTargetVelocity / 2)) < 40) {
                flywheelDecreasing = false;
            }

            //#endregion

            // update pedro driving with stick values and current heading
            DrivePowers powers = ManualDrive.fieldCentric(
                    gamepad1.left_stick_y * inputMultiplier,
                    -gamepad1.left_stick_x * inputMultiplier,
                    -turn,
                    -follower.pose().heading()
            );

            // drive normally, but hold in place (pedro autocorrect) when not moving
            ManualDrive.driveOrHold(follower, powers);
            follower.update();

            //#region TELEMETRY
            flywheelVelocity = flywheel.getVelocity();

            telemetry.addLine(team == 1 ? "RED TEAM" : "BLUE TEAM");
            telemetry.addLine(rightHiveUp ? "RIGHT HIVE UP" : "LEFT HIVE UP");
            telemetry.addLine();
            telemetry.addLine("STATUS:");
            telemetry.addData("  Slow Mode", slowmodeOn ? "ON" : "OFF");
            telemetry.addData("  Flywheel Status", flywheelReady ? "READY" : "");
            telemetry.addData("  Autoaim", autoaimStatus == 1 ? "Odometry" : (autoaimStatus == 2 ? ("Limelight (" + String.valueOf(numTagsVisible) + " tags)") : ""));
            telemetry.addLine();

            telemetry.addLine("POSE:");
            telemetry.addData("  Robot X", "%.2f", fieldX);
            telemetry.addData("  Robot Y", "%.2f", fieldY);
            telemetry.addData("  Robot Heading", Math.toDegrees(currentHeadingRad));
            telemetry.addLine();
            telemetry.addLine("FLYWHEEL:");
            telemetry.addData("  Flywheel Target Speed (ticks/s)", flywheelTargetVelocity);
            telemetry.addData("  Flywheel Actual Power (ticks/s)", "%.1f", flywheelVelocity);
            if (autoaimStatus != 0) {
                telemetry.addLine("");
                telemetry.addLine("AUTOAIM:");
                telemetry.addData("  Turn Power", "%.3f", turn);
                telemetry.addData("  Distance", "%.2f", distToHive);
            }
            //#endregion

            prevGamepad1.copy(gamepad1);
            prevGamepad2.copy(gamepad2);
        }
    }
}