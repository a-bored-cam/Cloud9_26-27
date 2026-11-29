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
public class ExampleAuto extends OpMode {
    private Follower follower;
    private DcMotor intake;
    private DcMotor flywheel;
    private DcMotor cycler;

    private final PoseFactory p = PoseFactory.degrees(); // the factory we added before, we are still at the top of the class

    private final Pose startPose = p.of(24, 24, 0);
    private final Pose park = p.of(48, 48, 90);


    @Override
    public void init() {

        follower = Constants.create(hardwareMap);

        intake = hardwareMap.get(DcMotor.class, "intake");
        flywheel = hardwareMap.get(DcMotor.class, "flywheel");
        cycler = hardwareMap.get(DcMotor.class, "cycler");



    }

    @Override
    public void start() {

    }

    @Override 
    public void loop() {

    }
}