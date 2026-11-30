package org.firstinspires.ftc.teamcode;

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

@TeleOp(name = "Test TeleOp")
public class ExTeleOp extends OpMode {

    private Follower follower;
    private DcMotor intake;
    // private DcMotor cycler;
    private DcMotorEx flywheel;
    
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

        // gamepad roles:
        //      1 (yellow): main driver, controls movement + intake/shooting
        //      2 (purple): secondary driver, controls flywheel power + a few other things
        gamepad1.setLedColor(255.0, 210.0, 0.0, Gamepad.LED_DURATION_CONTINUOUS);
        gamepad2.setLedColor(0.0, 0.0, 255.0, Gamepad.LED_DURATION_CONTINUOUS);
    }

    @Override
    public void loop() {
        
        // either driver hitting options resets heading for pedro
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


        // #region 
        // set to zero by default
        // cycler.setPower(0.0);
        intake.setPower(0.0);
        
        // if either driver wants to back intake or cycler, that takes priority
        if (gamepad1.right_bumper || gamepad1.left_bumper || gamepad2.right_bumper || gamepad2.left_bumper) {
            // right bumper to back cycler
            if (gamepad1.right_bumper || gamepad2.right_bumper) {
                // cycler.setPower(1.0);
                // TODO: add indexer going backwards
            }
            // left bumper to back intake
            if (gamepad1.left_bumper || gamepad2.left_bumper) {
                intake.setPower(1.0);
            }

        }
        // normal cycler use turns BOTH cycler and intake on
        else if (gamepad1.right_trigger_pressed) {
            // cycler.setPower(-1.0);
            // TODO: make indexer shoot
            intake.setPower(-1.0);
        }
        // normal intake use, only turns intake on
        else if (gamepad1.left_trigger_pressed) {
            intake.setPower(-1.0);
        }


        

        // if (flywheelReady) {
        //     gamepad1.rumble(0.05, 0.05, Gamepad.RUMBLE_DURATION_CONTINUOUS);
        // }
        // else {
        //     gamepad1.stopRumble();
        // }


        if (gamepad1.triangle && !prevGamepad1.triangle) {
            slowmodeOn = !slowmodeOn;
            gamepad1.rumble(200);
        }

        inputMultiplier = slowmodeOn ? SLOWMODE_POWER : 1.0; 

        DrivePowers powers = ManualDrive.fieldCentric(
                -gamepad1.left_stick_y * inputMultiplier,
                -gamepad1.left_stick_x * inputMultiplier,
                -gamepad1.right_stick_x * inputMultiplier,
                follower.pose().heading()
        );

        ManualDrive.driveOrHold(follower, powers);
        follower.update();

        Pose robotPose = follower.pose(); // returns a Pose object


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

        
        prevGamepad1.copy(gamepad1);
        prevGamepad2.copy(gamepad2);
    }
}