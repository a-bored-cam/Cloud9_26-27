package org.firstinspires.ftc.teamcode;

import com.qualcomm.robotcore.eventloop.opmode.OpMode;
import com.qualcomm.robotcore.eventloop.opmode.Autonomous;

import com.qualcomm.robotcore.hardware.DcMotor;

import com.pedropathing.follower.Follower;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;

import org.firstinspires.ftc.teamcode.pedro.Constants;
import com.pedropathing.drivetrain.DrivePowers;
import com.pedropathing.follower.ManualDrive;
import com.pedropathing.math.Pose;

import com.pedropathing.api.PoseFactory;
@Autonomous 
public class SimpleAutoPathing extends OpMode {
    private Follower follower;
    private Timer pathTimer,  opModeTimer;
    public enum State {
        START,  DRIVE_TO_PARK,  PARKED
    }
    
    PathState pathState;
    private final Pose startPose = new Pose(24, 24, 0);
    private final Pose shootPose = new Pose(48, 24, 0);
    private  PathChain driveStartShoot;

    public void buildPath() {
        driveStartShoot = follower.pathBuilder()
            .addPath(new BezierLine(startPose, shootPose))
            .setLinearHeadingInterpolation(startPose.getHeading(), shootPose.getHeading())
            .build();
    }

        public void statePathUpdate() {
        switch(pathState) {
            case DRIVE_START_SHOOT_:
                follower.followPath(driveStartShoot, true);
                pathState = PathState.SHOOT_PRELOAD;
                break;
             case SHOOT_PRELOAD: 
                if (!follower.isBusy()) {
                    telemetry.addLine().addData("Path State", "Finished Path");
                    break;
                }
            }

    @Override 
    Public void init() {
;
    }

    @Override 
    Public void loop() {
        


    }
}