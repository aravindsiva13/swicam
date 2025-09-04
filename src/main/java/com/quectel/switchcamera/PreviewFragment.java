package com.quectel.switchcamera;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.ImageFormat;
import android.graphics.SurfaceTexture;
import android.hardware.camera2.CameraAccessException;
import android.hardware.camera2.CameraCaptureSession;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraDevice;
import android.hardware.camera2.CameraManager;
import android.hardware.camera2.CameraMetadata;
import android.hardware.camera2.CaptureRequest;
import android.hardware.camera2.TotalCaptureResult;
import android.media.Image;
import android.media.ImageReader;
import android.media.MediaRecorder;
import android.os.Build;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.RequiresApi;
import androidx.core.app.ActivityCompat;
import androidx.fragment.app.Fragment;
import androidx.legacy.app.FragmentCompat;
import androidx.preference.PreferenceManager;

import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;
import android.os.Message;
import android.os.SystemClock;
import android.util.Log;
import android.util.SparseIntArray;
import android.view.LayoutInflater;
import android.view.Surface;
import android.view.TextureView;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.lang.ref.WeakReference;
import java.nio.ByteBuffer;
import java.text.DecimalFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class PreviewFragment extends Fragment implements FragmentCompat.OnRequestPermissionsResultCallback, View.OnClickListener {

    private final static String TAG = "PreviewFragment";
    private static final String ARG_PARAM1 = "param1";
    private static final String ARG_PARAM2 = "param2";

    private boolean openFlag0 = false;
    private boolean openFlag1 = false;
    private String mParam1;
    private String mParam2;

    private static int PREVIEW_WIDTH_NOW = 1280;
    private static int PREVIEW_HEIGHT_NOW = 720;

    private static final int REQUEST_CAMERA_PERMISSION = 1;
    private CameraManager manager;

    private static final String[] CAMERA_PERMISSIONS = {
            Manifest.permission.CAMERA,
            Manifest.permission.RECORD_AUDIO
    };

    private final int REFRESH_DURATION0 = 0x01;
    private final int REFRESH_DURATION1 = 0x02;
    private final int CLEAR_DURATION0 = 0x03;
    private final int CLEAR_DURATION1 = 0x04;

    private CameraDevice mCameraDevice0, mCameraDevice1;
    private TextureView mTextureView0, mTextureView1;
    private TextView recordDuration0, recordDuration1;
    private Button open0, takePicButton0, recordButton0, settingsButton;
    private Button open1, takePicButton1, recordButton1;

    private CaptureRequest.Builder mPreviewBuilder0, mPreviewBuilder1;
    private Handler mBackgroundHandler0, mBackgroundHandler1;
    private HandlerThread mBackgroundThread0, mBackgroundThread1;
    private CameraCaptureSession mPreviewSession0, mPreviewSession1;

    private ImageReader rawImageReader0, rawImageReader1;
    private File mFile0, mFile1;
    private Surface previewSurface0, previewSurface1;
    private SparseIntArray ORIENTATIONS;
    private SparseIntArray INVERSE_ORIENTATIONS = new SparseIntArray();
    private int sensorOrientation;

    private MediaRecorder mMediaRecorder0, mMediaRecorder1;
    private String mNextVideoAbsolutePath0, mNextVideoAbsolutePath1;
    private static final int SENSOR_ORIENTATION_DEFAULT_DEGREES = 90;
    private static final int SENSOR_ORIENTATION_INVERSE_DEGREES = 270;
    private boolean mIsVideoRecording0 = false;
    private boolean mIsVideoRecording1 = false;
    private MyHandler mHandler0, mHandler1;
    private long startTime0, startTime1;


    private CameraDevice.StateCallback mStateCallback0 = new CameraDevice.StateCallback() {
        @RequiresApi(api = Build.VERSION_CODES.P)
        @Override
        public void onOpened(@NonNull CameraDevice cameraDevice) {
            Log.d(TAG, "onOpened");
            mCameraDevice0 = cameraDevice;
            setUpImageReader0();
            startPreview0();
        }

        @Override
        public void onDisconnected(@NonNull CameraDevice cameraDevice) {
        }

        @Override
        public void onError(@NonNull CameraDevice cameraDevice, int i) {
        }
    };

    private CameraDevice.StateCallback mStateCallback1 = new CameraDevice.StateCallback() {
        @RequiresApi(api = Build.VERSION_CODES.P)
        @Override
        public void onOpened(@NonNull CameraDevice cameraDevice) {
            Log.d(TAG, "onOpened");
            mCameraDevice1 = cameraDevice;
            setUpImageReader1();
            startPreview1();
        }

        @Override
        public void onDisconnected(@NonNull CameraDevice cameraDevice) {
        }

        @Override
        public void onError(@NonNull CameraDevice cameraDevice, int i) {
        }
    };

    private TextureView.SurfaceTextureListener mSurfaceTextureListener0 = new TextureView.SurfaceTextureListener() {
        @Override
        public void onSurfaceTextureAvailable(@NonNull SurfaceTexture surfaceTexture, int i, int i1) {
            openCamera0("/dev/video0");
        }

        @Override
        public void onSurfaceTextureSizeChanged(@NonNull SurfaceTexture surfaceTexture, int i, int i1) {
        }

        @Override
        public boolean onSurfaceTextureDestroyed(@NonNull SurfaceTexture surfaceTexture) {
            return false;
        }

        @Override
        public void onSurfaceTextureUpdated(@NonNull SurfaceTexture surfaceTexture) {
        }
    };

    private TextureView.SurfaceTextureListener mSurfaceTextureListener1 = new TextureView.SurfaceTextureListener() {
        @Override
        public void onSurfaceTextureAvailable(@NonNull SurfaceTexture surfaceTexture, int i, int i1) {
            openCamera1("/dev/video2");
        }

        @Override
        public void onSurfaceTextureSizeChanged(@NonNull SurfaceTexture surfaceTexture, int i, int i1) {
        }

        @Override
        public boolean onSurfaceTextureDestroyed(@NonNull SurfaceTexture surfaceTexture) {
            return false;
        }

        @Override
        public void onSurfaceTextureUpdated(@NonNull SurfaceTexture surfaceTexture) {
        }
    };

    public static PreviewFragment getInstance() {
        return new PreviewFragment();
    }

    public static PreviewFragment newInstance(String param1, String param2) {
        PreviewFragment fragment = new PreviewFragment();
        Bundle args = new Bundle();
        args.putString(ARG_PARAM1, param1);
        args.putString(ARG_PARAM2, param2);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            mParam1 = getArguments().getString(ARG_PARAM1);
            mParam2 = getArguments().getString(ARG_PARAM2);
        }
        manager = (CameraManager) requireActivity().getSystemService(Context.CAMERA_SERVICE);
        mHandler0 = new MyHandler(this);
        mHandler1 = new MyHandler(this);
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_preview, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        mTextureView0 = view.findViewById(R.id.textureview0);
        open0 = view.findViewById(R.id.open0);
        takePicButton0 = view.findViewById(R.id.takePicture0);
        recordButton0 = view.findViewById(R.id.recordVideo0);
        settingsButton = view.findViewById(R.id.settings);
        recordDuration0 = view.findViewById(R.id.record_duration0);

        mTextureView1 = view.findViewById(R.id.textureview1);
        open1 = view.findViewById(R.id.open1);
        takePicButton1 = view.findViewById(R.id.takePicture1);
        recordButton1 = view.findViewById(R.id.recordVideo1);
        recordDuration1 = view.findViewById(R.id.record_duration1);

        open0.setOnClickListener(this);
        takePicButton0.setOnClickListener(this);
        recordButton0.setOnClickListener(this);
        settingsButton.setOnClickListener(this);

        open1.setOnClickListener(this);
        takePicButton1.setOnClickListener(this);
        recordButton1.setOnClickListener(this);

        mFile0 = new File(requireActivity().
                getExternalFilesDir(null) + "/" + "image0.raw");

        mFile1 = new File(requireActivity().
                getExternalFilesDir(null) + "/" + "image1.raw");

        ORIENTATIONS = new SparseIntArray();
        ORIENTATIONS.append(Surface.ROTATION_0, 90);
        ORIENTATIONS.append(Surface.ROTATION_90, 0);
        ORIENTATIONS.append(Surface.ROTATION_180, 270);
        ORIENTATIONS.append(Surface.ROTATION_270, 180);

        INVERSE_ORIENTATIONS = new SparseIntArray();
        INVERSE_ORIENTATIONS.append(Surface.ROTATION_0, 270);
        INVERSE_ORIENTATIONS.append(Surface.ROTATION_90, 180);
        INVERSE_ORIENTATIONS.append(Surface.ROTATION_180, 90);
        INVERSE_ORIENTATIONS.append(Surface.ROTATION_270, 0);


        mMediaRecorder0 = new MediaRecorder();
        mMediaRecorder1 = new MediaRecorder();
    }

    @Override
    public void onResume() {
        super.onResume();
        startBackgroundThread();
        setUpConfigations();
    }

    @Override
    public void onPause() {
        super.onPause();
        Log.d(TAG, "onPause");
        closeCamera0();
        closeCamera1();
    }

    @SuppressLint("MissingPermission")
    private void openCamera0(String cameraId) {
        if (!hasPermissionsGranted(CAMERA_PERMISSIONS)) {
            Log.d(TAG, "hasPermissionsGranted");
            requestCameraPermission();
            return;
        }
        final Activity activity = getActivity();
        if (null == activity || activity.isFinishing()) {
            return;
        }

        try {
            Log.d(TAG, "openCamera||cameraId =" + cameraId);
            manager.openCamera(cameraId, mStateCallback0, null);
        } catch (CameraAccessException e) {
            e.printStackTrace();
        }
    }

    @SuppressLint("MissingPermission")
    private void openCamera1(String cameraId) {
        if (!hasPermissionsGranted(CAMERA_PERMISSIONS)) {
            Log.d(TAG, "hasPermissionsGranted");
            requestCameraPermission();
            return;
        }
        final Activity activity = getActivity();
        if (null == activity || activity.isFinishing()) {
            return;
        }

        try {
            Log.d(TAG, "openCamera||cameraId =" + cameraId);
            manager.openCamera(cameraId, mStateCallback1, null);
        } catch (CameraAccessException e) {
            e.printStackTrace();
        }
    }

    private boolean hasPermissionsGranted(String[] permissions) {
        for (String permission : permissions) {
            if (ActivityCompat.checkSelfPermission(getActivity(), permission)
                    != PackageManager.PERMISSION_GRANTED) {
                return false;
            }
        }
        return true;
    }


    private void requestCameraPermission() {
        if (shouldShowRequestPermissionRationale(Manifest.permission.CAMERA)) {
        } else {
            requestPermissions(CAMERA_PERMISSIONS, REQUEST_CAMERA_PERMISSION);
        }
    }

    @RequiresApi(api = Build.VERSION_CODES.P)
    private void startPreview0() {
        SurfaceTexture mSurfaceTexture = mTextureView0.getSurfaceTexture();
        assert mSurfaceTexture != null;
        Log.d(TAG, "startPreview0||PREVIEW_WIDTH_NOW =" + PREVIEW_WIDTH_NOW);
        mSurfaceTexture.setDefaultBufferSize(PREVIEW_WIDTH_NOW, PREVIEW_HEIGHT_NOW);
        try {
            mPreviewBuilder0 = mCameraDevice0.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW);
            previewSurface0 = new Surface(mSurfaceTexture);
            mPreviewBuilder0.addTarget(previewSurface0);

            Surface rawSurface = rawImageReader0.getSurface();
//            mPreviewBuilder.addTarget(rawSurface);
//            Collections.singletonList(previewSurface)
//            Arrays.asList(previewSurface, rawSurface);
            mCameraDevice0.createCaptureSession(Arrays.asList(previewSurface0), new CameraCaptureSession.StateCallback() {
                @Override
                public void onConfigured(@NonNull CameraCaptureSession cameraCaptureSession) {
                    mPreviewSession0 = cameraCaptureSession;
                    updatePreview0();
                    Log.d(TAG, "harrison||onConfigured");
                }

                @Override
                public void onConfigureFailed(@NonNull CameraCaptureSession cameraCaptureSession) {

                }
            }, mBackgroundHandler0);
        } catch (CameraAccessException e) {
            e.printStackTrace();
        }
    }

    @RequiresApi(api = Build.VERSION_CODES.P)
    private void startPreview1() {
        SurfaceTexture mSurfaceTexture = mTextureView1.getSurfaceTexture();
        assert mSurfaceTexture != null;
        Log.d(TAG, "startPreview1||PREVIEW_WIDTH_NOW =" + PREVIEW_WIDTH_NOW);
        mSurfaceTexture.setDefaultBufferSize(PREVIEW_WIDTH_NOW, PREVIEW_HEIGHT_NOW);
        try {
            mPreviewBuilder1 = mCameraDevice1.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW);
            previewSurface1 = new Surface(mSurfaceTexture);
            mPreviewBuilder1.addTarget(previewSurface1);

            Surface rawSurface = rawImageReader1.getSurface();
//            mPreviewBuilder.addTarget(rawSurface);
//            Collections.singletonList(previewSurface)
//            Arrays.asList(previewSurface, rawSurface);
            mCameraDevice1.createCaptureSession(Arrays.asList(previewSurface1, rawSurface), new CameraCaptureSession.StateCallback() {
                @Override
                public void onConfigured(@NonNull CameraCaptureSession cameraCaptureSession) {
                    mPreviewSession1 = cameraCaptureSession;
                    updatePreview1();
                    Log.d(TAG, "harrison||onConfigured");
                }

                @Override
                public void onConfigureFailed(@NonNull CameraCaptureSession cameraCaptureSession) {

                }
            }, mBackgroundHandler1);
        } catch (CameraAccessException e) {
            e.printStackTrace();
        }
    }

    private void updatePreview0() {
        if (null == mCameraDevice0) {
            return;
        }
        try {
            setUpCaptureRequestBuilder(mPreviewBuilder0);
            HandlerThread thread = new HandlerThread("CameraPreview");
            thread.start();
            mPreviewSession0.setRepeatingRequest(mPreviewBuilder0.build(), null, mBackgroundHandler0);
        } catch (CameraAccessException e) {
            e.printStackTrace();
        }
    }

    private void updatePreview1() {
        if (null == mCameraDevice1) {
            return;
        }
        try {
            setUpCaptureRequestBuilder(mPreviewBuilder1);
            HandlerThread thread = new HandlerThread("CameraPreview");
            thread.start();
            mPreviewSession1.setRepeatingRequest(mPreviewBuilder1.build(), null, mBackgroundHandler1);
        } catch (CameraAccessException e) {
            e.printStackTrace();
        }
    }

    private void setUpCaptureRequestBuilder(CaptureRequest.Builder builder) {
        builder.set(CaptureRequest.CONTROL_MODE, CameraMetadata.CONTROL_MODE_AUTO);
    }

    private void startBackgroundThread() {
        mBackgroundThread0 = new HandlerThread("CameraBackground0");
        mBackgroundThread0.start();
        mBackgroundHandler0 = new Handler(mBackgroundThread0.getLooper());

        mBackgroundThread1 = new HandlerThread("CameraBackground1");
        mBackgroundThread1.start();
        mBackgroundHandler1 = new Handler(mBackgroundThread1.getLooper());
    }

    private void stopBackgroundThread0() {
        mBackgroundThread0.quitSafely();
        try {
            mBackgroundThread0.join();
            mBackgroundThread0 = null;
            mBackgroundHandler0 = null;
        } catch (InterruptedException e) {
            e.printStackTrace();
        }
    }

    private void stopBackgroundThread1() {
        mBackgroundThread1.quitSafely();
        try {
            mBackgroundThread1.join();
            mBackgroundThread1 = null;
            mBackgroundHandler1 = null;
        } catch (InterruptedException e) {
            e.printStackTrace();
        }
    }

    private void closeCamera0() {
        closePreviewSession0();
        stopBackgroundThread0();
        if (null != mCameraDevice0) {
            mCameraDevice0.close();
            mCameraDevice0 = null;
        }
    }

    private void closeCamera1() {
        closePreviewSession1();
        stopBackgroundThread1();
        if (null != mCameraDevice1) {
            mCameraDevice1.close();
            mCameraDevice1 = null;
        }
    }

    private void closePreviewSession0() {
        if (mPreviewSession0 != null) {
            mPreviewSession0.close();
            mPreviewSession0 = null;
        }
    }

    private void closePreviewSession1() {
        if (mPreviewSession1 != null) {
            mPreviewSession1.close();
            mPreviewSession1 = null;
        }
    }

    @RequiresApi(api = Build.VERSION_CODES.P)
    @Override
    public void onClick(View view) {
        switch (view.getId()) {
            case R.id.open0:
                if (!openFlag0) {
                    openFlag0 = true;
                    open0.setText("关video0");
                //    closeCamera0();

                    if (mTextureView0.isAvailable()) {
                        Log.d(TAG, "available");
                        setUpImageReader0();
                        openCamera0("/dev/video0");
                    } else {
                        mTextureView0.setSurfaceTextureListener(mSurfaceTextureListener0);
                    }
                } else {
                    openFlag0 = false;
                    open0.setText("开video0");
                    closeCamera0();
                }
                break;
            case R.id.open1:
                if (!openFlag1) {
                    openFlag1 = true;
                    open1.setText("关video1");
            //        closeCamera1();

                    if (mTextureView1.isAvailable()) {
                        Log.d(TAG, "available");
                        openCamera1("/dev/video2");
                    } else {
                        mTextureView1.setSurfaceTextureListener(mSurfaceTextureListener1);
                    }
                } else {
                    openFlag1 = false;
                    open1.setText("开video1");
                    closeCamera1();
                }
                break;
            case R.id.takePicture0:
                capturePicture0();
                break;
            case R.id.takePicture1:
                capturePicture1();
                break;
            case R.id.recordVideo0:
                if (!mIsVideoRecording0) {
                    startRecordingVideo0();
                } else {
                    stopRecordingVideo0();
                }
                break;
            case R.id.recordVideo1:
                if (!mIsVideoRecording1) {
                    startRecordingVideo1();
                } else {
                    stopRecordingVideo1();
                }
                break;
            case R.id.settings:
                Log.d(TAG, "settings clicked");
                Intent intent = new Intent(getActivity(), SettingsActivity.class);
                startActivity(intent);
                break;
        }
    }

    private void setUpImageReader0() {
        Log.d(TAG, "setUpImageReader0||mFile =" + mFile0.getPath());
        rawImageReader0 = ImageReader.newInstance
                (PREVIEW_WIDTH_NOW, PREVIEW_HEIGHT_NOW, ImageFormat.JPEG, 1);
        rawImageReader0.setOnImageAvailableListener(imageReader -> {
            Image image = imageReader.acquireLatestImage();
            new Thread(new ImageSaver0(image, getActivity())).start();
        }, mBackgroundHandler0);
    }

    private void setUpImageReader1() {
        Log.d(TAG, "setUpImageReader1||mFile =" + mFile1.getPath());
        rawImageReader1 = ImageReader.newInstance
                (PREVIEW_WIDTH_NOW, PREVIEW_HEIGHT_NOW, ImageFormat.JPEG, 1);
        rawImageReader1.setOnImageAvailableListener(imageReader -> {
            Image image = imageReader.acquireLatestImage();
            new Thread(new ImageSaver1(image, getActivity())).start();
        }, mBackgroundHandler1);
    }

    private void setUpConfigations() {
        if (null != getActivity()) {
            SharedPreferences mPref = PreferenceManager.getDefaultSharedPreferences(getActivity());
            String resolution = mPref.getString("resolution", "720p");
            boolean gps = mPref.getBoolean("gps", false);
            Log.d(TAG, "resolution =" + resolution + "||gps =" + gps);

            assert resolution != null;
            switch (resolution) {
                case "480p":
                    PREVIEW_WIDTH_NOW = 640;
                    PREVIEW_HEIGHT_NOW = 480;
                    break;
                case "720p":
                    PREVIEW_WIDTH_NOW = 1280;
                    PREVIEW_HEIGHT_NOW = 720;
                    break;
                case "1080p":
                    PREVIEW_WIDTH_NOW = 1920;
                    PREVIEW_HEIGHT_NOW = 1080;
                    break;
                case "4k":
                    PREVIEW_WIDTH_NOW = 3840;
                    PREVIEW_HEIGHT_NOW = 2160;
                    break;
            }
        }
    }

    private void capturePicture0() {
        Log.d(TAG, "capturePicture0");
        try {
            //首先我们创建请求拍照的CaptureRequest
            final CaptureRequest.Builder mCaptureBuilder = mCameraDevice0.createCaptureRequest(CameraDevice.TEMPLATE_STILL_CAPTURE);
            //获取屏幕方向
            int rotation = requireActivity().getWindowManager().getDefaultDisplay().getRotation();

            CameraCharacteristics characteristics
                    = manager.getCameraCharacteristics("/dev/video0");
            sensorOrientation = characteristics.get(CameraCharacteristics.SENSOR_ORIENTATION);

            mCaptureBuilder.addTarget(previewSurface0);
            mCaptureBuilder.addTarget(rawImageReader0.getSurface());

            Log.d(TAG, "rotation =" + rotation);
            //设置拍照方向
            mCaptureBuilder.set(CaptureRequest.JPEG_ORIENTATION,
                    (ORIENTATIONS.get(rotation) + sensorOrientation + 270) % 360);

            //停止预览
            mPreviewSession0.stopRepeating();

            //开始拍照，然后回调上面的接口重启预览，因为mCaptureBuilder设置ImageReader作为target，所以会自动回调ImageReader的onImageAvailable()方法保存图片
            CameraCaptureSession.CaptureCallback captureCallback = new CameraCaptureSession.CaptureCallback() {

                @Override
                public void onCaptureCompleted(@NonNull CameraCaptureSession session, @NonNull CaptureRequest request, @NonNull TotalCaptureResult result) {
                    updatePreview0();
                }
            };

            mPreviewSession0.capture(mCaptureBuilder.build(), captureCallback, mBackgroundHandler0);
        } catch (CameraAccessException e) {
            e.printStackTrace();
        }
    }

    private void capturePicture1() {
        Log.d(TAG, "capturePicture1");
        try {
            //首先我们创建请求拍照的CaptureRequest
            final CaptureRequest.Builder mCaptureBuilder = mCameraDevice1.createCaptureRequest(CameraDevice.TEMPLATE_STILL_CAPTURE);
            //获取屏幕方向
            int rotation = requireActivity().getWindowManager().getDefaultDisplay().getRotation();

            CameraCharacteristics characteristics
                    = manager.getCameraCharacteristics("/dev/video2");
            sensorOrientation = characteristics.get(CameraCharacteristics.SENSOR_ORIENTATION);

            mCaptureBuilder.addTarget(previewSurface1);
            mCaptureBuilder.addTarget(rawImageReader1.getSurface());

            Log.d(TAG, "rotation =" + rotation);
            //设置拍照方向
            mCaptureBuilder.set(CaptureRequest.JPEG_ORIENTATION,
                    (ORIENTATIONS.get(rotation) + sensorOrientation + 270) % 360);

            //停止预览
            mPreviewSession1.stopRepeating();

            //开始拍照，然后回调上面的接口重启预览，因为mCaptureBuilder设置ImageReader作为target，所以会自动回调ImageReader的onImageAvailable()方法保存图片
            CameraCaptureSession.CaptureCallback captureCallback = new CameraCaptureSession.CaptureCallback() {

                @Override
                public void onCaptureCompleted(@NonNull CameraCaptureSession session, @NonNull CaptureRequest request, @NonNull TotalCaptureResult result) {
                    updatePreview1();
                }
            };

            mPreviewSession1.capture(mCaptureBuilder.build(), captureCallback, mBackgroundHandler1);
        } catch (CameraAccessException e) {
            e.printStackTrace();
        }
    }

    private String getVideoFilePath(Context context) {
        final File dir = context.getExternalFilesDir(null);
        SimpleDateFormat simpleDateFormat = new SimpleDateFormat("yyyyMMddHHmmss", Locale.US);
        Date date = new Date(System.currentTimeMillis());
        String formatString = simpleDateFormat.format(date);
        return (dir == null ? "" : (dir.getAbsolutePath() + "/"))
                + formatString + ".mp4";
    }

    private void startRecordingVideo0() {
        if (null == mCameraDevice0 || !mTextureView0.isAvailable()) {
            return;
        }
        Log.d(TAG, "startRecordingVideo0 start");
        startTime0 = SystemClock.elapsedRealtime();
        mHandler0.sendEmptyMessage(REFRESH_DURATION0);
        try {
            closePreviewSession0();

            setUpMediaRecorder0();
            SurfaceTexture texture = mTextureView0.getSurfaceTexture();
            assert texture != null;
            texture.setDefaultBufferSize(PREVIEW_WIDTH_NOW, PREVIEW_HEIGHT_NOW);
            mPreviewBuilder0 = mCameraDevice0.createCaptureRequest(CameraDevice.TEMPLATE_RECORD);
            List<Surface> surfaces = new ArrayList<>();

            // Set up Surface for the camera preview
            Surface previewSurface = new Surface(texture);
            surfaces.add(previewSurface);
            mPreviewBuilder0.addTarget(previewSurface);

            // Set up Surface for the MediaRecorder
            Surface recorderSurface = mMediaRecorder0.getSurface();
            surfaces.add(recorderSurface);
            mPreviewBuilder0.addTarget(recorderSurface);

//            Surface imageReaderSurface = mImageReader.getSurface();
////CaptureRequest添加imageReaderSurface，不加的话就会导致ImageReader的onImageAvailable()方法不会回调
//            surfaces.add(imageReaderSurface);
//            mPreviewBuilder.addTarget(imageReaderSurface);

            // Start a capture session
            // Once the session starts, we can update the UI and start recording
            mCameraDevice0.createCaptureSession(surfaces, new CameraCaptureSession.StateCallback() {

                @Override
                public void onConfigured(@NonNull CameraCaptureSession cameraCaptureSession) {
                    mPreviewSession0 = cameraCaptureSession;
                    updatePreview0();
                    requireActivity().runOnUiThread(() -> {
                        // UI
                        recordButton0.setText("停止录像");
                        mIsVideoRecording0 = true;
                        mMediaRecorder0.start();
                    });
                }

                @Override
                public void onConfigureFailed(@NonNull CameraCaptureSession cameraCaptureSession) {
                    Activity activity = getActivity();
                    if (null != activity) {
                        Toast.makeText(activity, "Failed", Toast.LENGTH_SHORT).show();
                    }
                }
            }, mBackgroundHandler0);
        } catch (CameraAccessException | IOException e) {
            e.printStackTrace();
        }
        Log.d(TAG, "startRecordingVideo0 end");
    }

    private void startRecordingVideo1() {
        if (null == mCameraDevice1 || !mTextureView1.isAvailable()) {
            return;
        }
        Log.d(TAG, "startRecordingVideo1 start");
        startTime1 = SystemClock.elapsedRealtime();
        mHandler1.sendEmptyMessage(REFRESH_DURATION1);
        try {
            closePreviewSession1();

            setUpMediaRecorder1();
            SurfaceTexture texture = mTextureView1.getSurfaceTexture();
            assert texture != null;
            texture.setDefaultBufferSize(PREVIEW_WIDTH_NOW, PREVIEW_HEIGHT_NOW);
            mPreviewBuilder1 = mCameraDevice1.createCaptureRequest(CameraDevice.TEMPLATE_RECORD);
            List<Surface> surfaces = new ArrayList<>();

            // Set up Surface for the camera preview
            Surface previewSurface = new Surface(texture);
            surfaces.add(previewSurface);
            mPreviewBuilder1.addTarget(previewSurface);

            // Set up Surface for the MediaRecorder
            Surface recorderSurface = mMediaRecorder1.getSurface();
            surfaces.add(recorderSurface);
            mPreviewBuilder1.addTarget(recorderSurface);

//            Surface imageReaderSurface = mImageReader.getSurface();
////CaptureRequest添加imageReaderSurface，不加的话就会导致ImageReader的onImageAvailable()方法不会回调
//            surfaces.add(imageReaderSurface);
//            mPreviewBuilder.addTarget(imageReaderSurface);

            // Start a capture session
            // Once the session starts, we can update the UI and start recording
            mCameraDevice1.createCaptureSession(surfaces, new CameraCaptureSession.StateCallback() {

                @Override
                public void onConfigured(@NonNull CameraCaptureSession cameraCaptureSession) {
                    mPreviewSession1 = cameraCaptureSession;
                    updatePreview1();
                    requireActivity().runOnUiThread(() -> {
                        // UI
                        recordButton1.setText("停止录像");
                        mIsVideoRecording1 = true;
                        mMediaRecorder1.start();
                    });
                }

                @Override
                public void onConfigureFailed(@NonNull CameraCaptureSession cameraCaptureSession) {
                    Activity activity = getActivity();
                    if (null != activity) {
                        Toast.makeText(activity, "Failed", Toast.LENGTH_SHORT).show();
                    }
                }
            }, mBackgroundHandler1);
        } catch (CameraAccessException | IOException e) {
            e.printStackTrace();
        }
        Log.d(TAG, "startRecordingVideo1 end");
    }

    @RequiresApi(api = Build.VERSION_CODES.P)
    private void stopRecordingVideo0() {
        Log.d(TAG, "stopRecordingVideo0 start");
        mIsVideoRecording0 = false;
        recordButton0.setText("开始录像");
        // Stop recording
        mMediaRecorder0.stop();
        mMediaRecorder0.reset();
        mHandler0.sendEmptyMessage(CLEAR_DURATION0);

        Activity activity = getActivity();
        if (null != activity) {
            Toast.makeText(activity, "Video saved: " + mNextVideoAbsolutePath0,
                    Toast.LENGTH_SHORT).show();
            Log.d(TAG, "Video saved: " + mNextVideoAbsolutePath0);
        }
        mNextVideoAbsolutePath0 = null;
//        updatePreview();
        try {
            Thread.sleep(50);
        }catch(Exception ex) {
            ex.printStackTrace();
        }
        Log.d(TAG, "stopRecordingVideo0 end");
        startPreview0();
    }

    @RequiresApi(api = Build.VERSION_CODES.P)
    private void stopRecordingVideo1() {
        Log.d(TAG, "stopRecordingVideo1 start");
        mIsVideoRecording1 = false;
        recordButton1.setText("开始录像");
        // Stop recording
        mMediaRecorder1.stop();
        mMediaRecorder1.reset();
        mHandler1.sendEmptyMessage(CLEAR_DURATION1);

        Activity activity = getActivity();
        if (null != activity) {
            Toast.makeText(activity, "Video saved: " + mNextVideoAbsolutePath1,
                    Toast.LENGTH_SHORT).show();
            Log.d(TAG, "Video saved: " + mNextVideoAbsolutePath1);
        }
        mNextVideoAbsolutePath1 = null;
//        updatePreview();
        try {
            Thread.sleep(50);
        }catch(Exception ex) {
            ex.printStackTrace();
        }
        Log.d(TAG, "stopRecordingVideo1 end");
        startPreview1();
    }

    private void setUpMediaRecorder0() throws IOException {
        final Activity activity = getActivity();
        if (null == activity) {
            return;
        }
//        mMediaRecorder.setAudioSource(MediaRecorder.AudioSource.MIC);
//        mMediaRecorder.setVideoSource(MediaRecorder.VideoSource.SURFACE);
        mMediaRecorder0.setVideoSource(MediaRecorder.VideoSource.SURFACE);

        mMediaRecorder0.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4);
        if (mNextVideoAbsolutePath0 == null || mNextVideoAbsolutePath0.isEmpty()) {
            mNextVideoAbsolutePath0 = getVideoFilePath(getActivity());
            Log.d(TAG, "mNextVideoAbsolutePath0 =" + mNextVideoAbsolutePath0);
        }
        mMediaRecorder0.setOutputFile(mNextVideoAbsolutePath0);
        mMediaRecorder0.setVideoEncodingBitRate(10000000);
        mMediaRecorder0.setVideoFrameRate(30);
        // mMediaRecorder.setVideoSize(mVideoSize.getWidth(), mVideoSize.getHeight());
        Log.d(TAG, "setUpMediaRecorder0 PREVIEW_WIDTH_NOW = " +PREVIEW_WIDTH_NOW);
        mMediaRecorder0.setVideoSize(PREVIEW_WIDTH_NOW, PREVIEW_HEIGHT_NOW);

        mMediaRecorder0.setVideoEncoder(MediaRecorder.VideoEncoder.H264);
//        mMediaRecorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC);
        int rotation = activity.getWindowManager().getDefaultDisplay().getRotation();
        switch (sensorOrientation) {
            case SENSOR_ORIENTATION_DEFAULT_DEGREES:
                mMediaRecorder0.setOrientationHint(ORIENTATIONS.get(rotation));
                break;
            case SENSOR_ORIENTATION_INVERSE_DEGREES:
                mMediaRecorder0.setOrientationHint(INVERSE_ORIENTATIONS.get(rotation));
                break;
        }
        mMediaRecorder0.prepare();
    }

    private void setUpMediaRecorder1() throws IOException {
        final Activity activity = getActivity();
        if (null == activity) {
            return;
        }
//        mMediaRecorder1.setAudioSource(MediaRecorder.AudioSource.MIC);
//        mMediaRecorder1.setVideoSource(MediaRecorder.VideoSource.SURFACE);
        mMediaRecorder1.setVideoSource(MediaRecorder.VideoSource.SURFACE);

        mMediaRecorder1.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4);
        if (mNextVideoAbsolutePath1 == null || mNextVideoAbsolutePath1.isEmpty()) {
            mNextVideoAbsolutePath1 = getVideoFilePath(getActivity());
            Log.d(TAG, "mNextVideoAbsolutePath =" + mNextVideoAbsolutePath1);
        }
        mMediaRecorder1.setOutputFile(mNextVideoAbsolutePath1);
        mMediaRecorder1.setVideoEncodingBitRate(10000000);
        mMediaRecorder1.setVideoFrameRate(30);
        // mMediaRecorder1.setVideoSize(mVideoSize.getWidth(), mVideoSize.getHeight());
        mMediaRecorder1.setVideoSize(PREVIEW_WIDTH_NOW, PREVIEW_HEIGHT_NOW);

        mMediaRecorder1.setVideoEncoder(MediaRecorder.VideoEncoder.H264);
//        mMediaRecorder1.setAudioEncoder(MediaRecorder.AudioEncoder.AAC);
        int rotation = activity.getWindowManager().getDefaultDisplay().getRotation();
        switch (sensorOrientation) {
            case SENSOR_ORIENTATION_DEFAULT_DEGREES:
                mMediaRecorder1.setOrientationHint(ORIENTATIONS.get(rotation));
                break;
            case SENSOR_ORIENTATION_INVERSE_DEGREES:
                mMediaRecorder1.setOrientationHint(INVERSE_ORIENTATIONS.get(rotation));
                break;
        }
        mMediaRecorder1.prepare();
    }

    public static class ImageSaver0 implements Runnable {
        private Image mImage;
        private File mImageFile;
        private Context mContext;

        public ImageSaver0(Image image, Context context) {
            mImage = image;
            mContext = context;
            SimpleDateFormat sdf = new SimpleDateFormat("yyyyMMddHHmmss", Locale.US);
            String dateStr = sdf.format(new Date());
            mImageFile = new File(mContext.getExternalFilesDir(null) +
                    "/cameraSwitch_" + dateStr + ".jpg");
            Log.d(TAG, "ImageSaver0||mImageFile =" + mImageFile.getPath());
        }

        @Override
        public void run() {
            ByteBuffer buffer = mImage.getPlanes()[0].getBuffer();
            byte[] data = new byte[buffer.remaining()];
            buffer.get(data);

            FileOutputStream fos = null;
            try {
                fos = new FileOutputStream(mImageFile);
                fos.write(data, 0, data.length);
            } catch (IOException e) {
                e.printStackTrace();
            } finally {
                mImageFile = null;
                mImage.close();
                if (fos != null) {
                    try {
                        fos.close();
                        fos = null;
                    } catch (IOException e) {
                        e.printStackTrace();
                    }
                }
            }
        }
    }

    public static class ImageSaver1 implements Runnable {
        private Image mImage;
        private File mImageFile;
        private Context mContext;

        public ImageSaver1(Image image, Context context) {
            mImage = image;
            mContext = context;
            SimpleDateFormat sdf = new SimpleDateFormat("yyyyMMddHHmmss", Locale.US);
            String dateStr = sdf.format(new Date());
            mImageFile = new File(mContext.getExternalFilesDir(null) +
                    "/cameraSwitch_" + dateStr + ".jpg");
            Log.d(TAG, "ImageSaver1||mImageFile =" + mImageFile.getPath());
        }

        @Override
        public void run() {
            ByteBuffer buffer = mImage.getPlanes()[0].getBuffer();
            byte[] data = new byte[buffer.remaining()];
            buffer.get(data);

            FileOutputStream fos = null;
            try {
                fos = new FileOutputStream(mImageFile);
                fos.write(data, 0, data.length);
            } catch (IOException e) {
                e.printStackTrace();
            } finally {
                mImageFile = null;
                mImage.close();
                if (fos != null) {
                    try {
                        fos.close();
                        fos = null;
                    } catch (IOException e) {
                        e.printStackTrace();
                    }
                }
            }
        }
    }

    private static class MyHandler extends Handler {
        private WeakReference<PreviewFragment> fragment;
        private final int REFRESH_DURATION0 = 0x01;
        private final int REFRESH_DURATION1 = 0x02;
        private final int CLEAR_DURATION0 = 0x03;
        private final int CLEAR_DURATION1 = 0x04;

        private MyHandler(PreviewFragment previewFragment) {
            fragment = new WeakReference<>(previewFragment);
        }

        @Override
        public void handleMessage(@NonNull Message msg) {
            super.handleMessage(msg);
            if (null == fragment.get()) {
                return;
            }
            switch (msg.what) {
                case REFRESH_DURATION0:
                    int time0 = (int) ((SystemClock.elapsedRealtime() - fragment.get().startTime0) / 1000);
                    String hh0 = new DecimalFormat("00").format(time0 / 3600);
                    String mm0 = new DecimalFormat("00").format(time0 % 3600 / 60);
                    String ss0 = new DecimalFormat("00").format(time0 % 60);
                    fragment.get().recordDuration0.setText(hh0 + ":" + mm0 + ":" + ss0);
                    sendEmptyMessageDelayed(REFRESH_DURATION0, 1000);
                    break;
                case REFRESH_DURATION1:
                    int time1 = (int) ((SystemClock.elapsedRealtime() - fragment.get().startTime1) / 1000);
                    String hh1 = new DecimalFormat("00").format(time1 / 3600);
                    String mm1 = new DecimalFormat("00").format(time1 % 3600 / 60);
                    String ss1 = new DecimalFormat("00").format(time1 % 60);
                    fragment.get().recordDuration1.setText(hh1 + ":" + mm1 + ":" + ss1);
                    sendEmptyMessageDelayed(REFRESH_DURATION1, 1000);
                    break;
                case CLEAR_DURATION0:
                    fragment.get().recordDuration0.setText("00:00:00");
                    break;
                case CLEAR_DURATION1:
                    fragment.get().recordDuration1.setText("00:00:00");
                    break;
                default:
                    break;
            }
        }
    }
}