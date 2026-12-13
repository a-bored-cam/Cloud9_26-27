package org.firstinspires.ftc.teamcode.autos;

import org.firstinspires.ftc.teamcode.*;;;

import org.firstinspires.ftc.teamcode.OpModeStorage;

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

import static com.pedropathing.api.Paths.*;

import com.pedropathing.paths.Path;


@Autonomous
public class RedFourAuto extends OpMode {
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

        follower.setPose(startPose);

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
    @Override
    public void stop() {
        OpModeStorage.autonomousEndPose = follower.pose(); //saves your position in that file
    }
}