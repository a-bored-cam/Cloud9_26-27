package org.firstinspires.ftc.teamcode;

import java.util.Arrays;
import java.util.List;

import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.hardware.Gamepad;
import com.pedropathing.follower.Follower;
import com.qualcomm.robotcore.eventloop.opmode.OpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;

import org.firstinspires.ftc.teamcode.pedro.Constants;

import com.pedropathing.drivetrain.DrivePowers;
import com.pedropathing.follower.ManualDrive;
import com.pedropathing.math.Pose;

import com.qualcomm.hardware.limelightvision.LLResult;
import com.qualcomm.hardware.limelightvision.LLResultTypes;
import com.qualcomm.hardware.limelightvision.LLStatus;
import com.qualcomm.hardware.limelightvision.Limelight3A;

@TeleOp(name = "Test TeleOp")
public class ExTeleOp extends OpMode {

    private Follower follower;
    private DcMotor intake;
    // private DcMotor cycler;
    private DcMotorEx flywheel;
    
    private Limelight3A limelight;

    private final double LIMELIGHT_PITCH_DEG = 42;
    private final double LIMELIGHT_HEIGHT_IN = 14.5;

    // used to see if a button has JUST BEEN pressed, mainly for toggling things like flywheel or slowmode
    private Gamepad prevGamepad1 = new Gamepad();
    private Gamepad prevGamepad2 = new Gamepad();

    
    private double flywheelTargetVelocity       = 1350.0;
    private double flywheelVelocity             = 0.0;
    // the limits on flywheel power that gamepad 2 can change
    private final double FLYWHEEL_MAX_VELOCITY  = 1500.0;
    private final double FLYWHEEL_MIN_VELOCITY  = 1200.0;
    // the increments that gamepad 2 can change flywheel by
    private final double FLYWHEEL_INCREMENT     = 25.0;

    // power constant to movement/turning in slowmode
    private final double SLOWMODE_POWER         = 0.5;

    boolean slowmodeOn = false;
    // changes to SLOWMODE_POWER when slowmode is on
    double inputMultiplier = 1.0;

    // purely dictated by user input, determines if flywheen is running
    boolean flywheelRunning = false;
    // true when flywheel is within 20 ticks/sec of target, and it isn't decreasing (as in the flywheel hasn't just turned off)
    boolean flywheelReady = false;
    // true when flywheel has JUST BEEN turned off, then goes to false when flywheel is about half of target velocity (so flywheelReady won't toggle on right after it is turned off)
    boolean flywheelDecreasing = false;

    boolean autoaiming = false;

    
    

    @Override
    public void init() {
        follower = Constants.create(hardwareMap);

        intake = hardwareMap.get(DcMotor.class, "intake");

        // no cycler anymore
        // cycler = hardwareMap.get(DcMotor.class, "cycler");

        flywheel = hardwareMap.get(DcMotorEx.class, "flywheel");
        flywheel.setMode(DcMotor.RunMode.STOP_AND_RESET_ENCODER);
        flywheel.setMode(DcMotor.RunMode.RUN_USING_ENCODER);

        flywheel.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.FLOAT);

        flywheelRunning = false;

        limelight = hardwareMap.get(Limelight3A.class, "limelight");
        limelight.setPollRateHz(100); // This sets how often we ask Limelight for data (100 times per second)
        limelight.pipelineSwitch(0);
        limelight.start(); // This tells Limelight to start looking!

        // gamepad roles:
        //      1 (yellow): main driver, controls movement + intake/shooting
        //      2 (blue):   secondary driver, controls flywheel power + a few other things
        gamepad1.setLedColor(255.0, 210.0, 0.0, Gamepad.LED_DURATION_CONTINUOUS);
        gamepad2.setLedColor(0.0, 0.0, 255.0, Gamepad.LED_DURATION_CONTINUOUS);
    }

    @Override
    public void loop() {
        
        // either driver hitting options resets heading for pedro ("zeros" the robot)
        if (gamepad1.options || gamepad2.options) {
            follower.setHeading(0);
            follower.hold(follower.pose());

            if (gamepad1.options) {
                gamepad1.rumble(200);
            }
            if (gamepad2.options) {
                gamepad2.rumble(200);
            }
        }

        // reset heading and position (coordinates offset by 9 in each to make it the robot's center)
        if (gamepad1.share || gamepad2.share) {
            follower.setHeading(0);
            follower.setX(9.0);
            follower.setY(9.0);
            follower.hold(follower.pose());
            if (gamepad1.share) {
                gamepad1.rumble(200);
            }
            if (gamepad2.share) {
                gamepad2.rumble(200);
            }
        }


        //#region FLYWHEEL

        // FLYWHEEL CONTROL LOGIC
        
        // flywheel toggle
        if ((gamepad1.square && !prevGamepad1.square) || (gamepad2.square && !prevGamepad2.square)) {
            // flip flywheel state
            flywheelRunning = !flywheelRunning;

            // if flywheel is getting TURNED OFF, then it is not ready and it is decreasing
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

        //#region AUTOAIM
        double aimTx = 0.0;
        double aimTy = 0.0;

        double autoaimTurn = 0.0;

        LLResult result = limelight.getLatestResult();
        if (result != null && result.isValid()) {
            List<Integer> targetIds = Arrays.asList(34, 35, 36, 37);

            double weightedTx = 0.0;
            double weightedTy = 0.0;
            double weightedDist = 0.0;

            double totalWeight = 0.0;
            double distanceMeters = 0.0;

            int numTagsVisible = 0;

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

            if (totalWeight > 0) {
                aimTx = weightedTx / totalWeight;
                aimTy = weightedTy / totalWeight;


                distanceMeters = 1;

                telemetry.addData("aimTx", aimTx);
                telemetry.addData("distance", distanceMeters);
                telemetry.addData("num tags seen", numTagsVisible);
            }

        } else {
            telemetry.addData("Limelight", "No Targets");
        }


        telemetry.addData("ll null", result == null);
        telemetry.addData("ll valid", result != null && result.isValid());

        if (gamepad1.right_trigger_pressed) {
            autoaiming = true;

            autoaimTurn = aimTx * 0.02;
            autoaimTurn = autoaimTurn > 1.0 ? 1.0 : (autoaimTurn < -1.0 ? -1.0 : autoaimTurn);
            // autoaimTurn = (Math.abs(autoaimTurn) < 0.1) ? 0.0 : autoaimTurn;

            telemetry.addData("aa turn", autoaimTurn);
            

        } else {
            autoaiming = false;
        }

        //#endregion

        // slowmode toggle
        if (gamepad1.triangle && !prevGamepad1.triangle) {
            slowmodeOn = !slowmodeOn;
            gamepad1.rumble(200);
        }

        // if slowmode on, the input multiplier is the slowmode power constant, else one (no effect)
        inputMultiplier = slowmodeOn ? SLOWMODE_POWER : 1.0; 


        // update pedro driving with stick values and current heading
        DrivePowers powers = ManualDrive.fieldCentric(
                -gamepad1.left_stick_y * inputMultiplier,
                -gamepad1.left_stick_x * inputMultiplier,
                (autoaiming ? -autoaimTurn : (-gamepad1.right_stick_x * inputMultiplier)),
                follower.pose().heading()
        );

        // drive normally, but hold in place (pedro autocorrect) when not moving
        ManualDrive.driveOrHold(follower, powers);
        follower.update();

        //#region TELEMETRY
        Pose robotPose = follower.pose(); // getting position

        flywheelVelocity = flywheel.getVelocity();

        telemetry.addLine("STATUS:"); 
        telemetry.addData("  Slow Mode", slowmodeOn ? "ON" : "OFF"); 
        telemetry.addData("  Flywheel Status", flywheelReady ? "READY" : ""); 
        telemetry.addLine(""); 
        telemetry.addLine("POSE:"); 
        telemetry.addData("  Robot X", robotPose.x());
        telemetry.addData("  Robot Y", robotPose.y());
        telemetry.addData("  Robot Heading", Math.toDegrees(robotPose.heading())); 
        telemetry.addLine(""); 
        telemetry.addLine("FLYWHEEL:"); 
        telemetry.addData("  Flywheel Target Speed (ticks/s)", flywheelTargetVelocity); 
        telemetry.addData("  Flywheel Actual Power (ticks/s)", "%.1f", flywheelVelocity); 
        // telemetry.addData("  Flywheel Status", (Math.abs(flywheelVelocity - flywheelTargetVelocity) < 40) ? "READY" : ""); 
        telemetry.addLine("---");
        //#endregion



        // copy gamepad states for next loop cycle. lets us toggle settings by comparing a buttons current and previous states
       
        // ex.  (gamepad1.a and not gamepad1.a) means it has JUST BEEN pressed, and we can do something.
        //       otherwise if we just do a simple (gamepad1.a) check, the setting will be toggled many times
        //       because buttons are held down for more than one robot loop cycle
        prevGamepad1.copy(gamepad1);
        prevGamepad2.copy(gamepad2);
    }
}