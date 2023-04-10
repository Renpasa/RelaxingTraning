package com.garmin.garminhealth.ui.sync;

import android.graphics.Color;
import android.graphics.Point;
import android.os.Bundle;
import android.view.Display;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TableLayout;
import android.widget.TableRow;
import android.widget.TableRow.LayoutParams;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.garmin.garminhealth.R;
import com.garmin.garminhealth.ui.BaseFragment;
import com.garmin.garminhealth.ui.charts.*;
import com.garmin.health.customlog.LoggedAccelerometerData;
import com.garmin.health.customlog.LoggedBBIData;
import com.garmin.health.customlog.LoggedGyroscopeData;
import com.garmin.health.customlog.LoggedHeartRateData;
import com.garmin.health.customlog.LoggedRespirationData;
import com.garmin.health.customlog.LoggedSpo2Data;
import com.garmin.health.customlog.LoggedStressData;
import com.garmin.health.customlog.LoggedZeroCrossingData;
import com.garmin.health.customlog.LoggingResult;
import com.garmin.health.database.dtos.*;
import com.github.mikephil.charting.charts.LineChart;
import com.github.mikephil.charting.listener.ChartTouchListener;
import com.github.mikephil.charting.listener.OnChartGestureListener;

import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.TimeZone;

/*
 * Copyright (c) 2017 Garmin International. All Rights Reserved.
 * <p></p>
 * This software is the confidential and proprietary information of
 * Garmin International.
 * You shall not disclose such Confidential Information and shall
 * use it only in accordance with the terms of the license agreement
 * you entered into with Garmin International.
 * <p></p>
 * Garmin International MAKES NO REPRESENTATIONS OR WARRANTIES ABOUT THE SUITABILITY OF THE
 * SOFTWARE, EITHER EXPRESS OR IMPLIED, INCLUDING BUT NOT LIMITED TO THE
 * IMPLIED WARRANTIES OF MERCHANTABILITY, FITNESS FOR A PARTICULAR
 * PURPOSE, OR NON-INFRINGEMENT. Garmin International SHALL NOT BE LIABLE FOR ANY DAMAGES
 * SUFFERED BY LICENSEE AS A RESULT OF USING, MODIFYING OR DISTRIBUTING
 * THIS SOFTWARE OR ITS DERIVATIVES.
 * <p></p>
 * Created by jacksoncol on 10/24/18.
 */
public class LoggingFragment extends BaseFragment
{
    private final static String TITLE = "title";
    public final static String LOGGING_RESULT = "logging.result";

    private static final int CHART_HEIGHT = 375;

    private int originalChartHeight = CHART_HEIGHT;

    private HeartRateLoggingChart mHrChart;
    private BBILoggingChart mBBIChart;
    private ZeroCrossingLoggingChart mZcChart;
    private StepLoggingChart mStepChart;
    private SpO2LoggingChart mSpo2Chart;
    private StressLoggingChart mStressChart;
    private RespirationLoggingChart mRespirationChart;
    private AccelerometerLoggingChart mAccelerometerChart;
    private GyroscopeLoggingChart mGyroscopeChart;

    public LoggingFragment() {}

    public static LoggingFragment getInstance(String title, LoggingResult loggingResult)
    {
        LoggingFragment loggingFragment = new LoggingFragment();

        Bundle bundle = new Bundle();
        bundle.putString(TITLE, title);
        bundle.putParcelable(LOGGING_RESULT, loggingResult);
        loggingFragment.setArguments(bundle);

        return loggingFragment;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState)
    {
        super.onCreate(savedInstanceState);

        if(getArguments() != null)
        {
            setTitleInActionBar(getArguments().getString(TITLE));
        }
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState)
    {
        super.onViewCreated(view, savedInstanceState);

        if(getArguments() == null || getArguments().getParcelable(LOGGING_RESULT) == null)
        {
            return;
        }

        LoggingResult result = getArguments().getParcelable(LOGGING_RESULT);

        if(result == null)
        {
            return;
        }

        mHrChart = view.findViewById(R.id.hr_logging_chart);
        mBBIChart = view.findViewById(R.id.hrv_logging_chart);
        mZcChart = view.findViewById(R.id.zero_crossing_logging_chart);
        mStepChart = view.findViewById(R.id.step_logging_chart);
        mSpo2Chart = view.findViewById(R.id.pulse_ox_logging_chart);
        mStressChart = view.findViewById(R.id.stress_logging_chart);
        mRespirationChart = view.findViewById(R.id.respiration_logging_chart);
        mAccelerometerChart = view.findViewById(R.id.accelerometer_logging_chart);
        mGyroscopeChart = view.findViewById(R.id.gyroscope_logging_chart);

        mHrChart.createChart(getArguments());
        mBBIChart.createChart(getArguments());
        mZcChart.createChart(getArguments());
        mStepChart.createChart(getArguments());
        mSpo2Chart.createChart(getArguments());
        mStressChart.createChart(getArguments());
        mRespirationChart.createChart(getArguments());
        mAccelerometerChart.createChart(getArguments());
        mGyroscopeChart.createChart(getArguments());

        List<Long> hrTimestamp = new ArrayList<>();
        List<Long> bbiTimestamp = new ArrayList<>();
        List<Long> zcTimestamp = new ArrayList<>();
        List<Long> spo2Timestamp = new ArrayList<>();
        List<Long> stressTimestamp = new ArrayList<>();
        List<Long> respirationTimestamp = new ArrayList<>();
        List<Long> accelerometerTimestamp = new ArrayList<>();
        List<Long> gyroscopeTimestamp = new ArrayList<>();

        if(result.getLoggedHeartRateList() != null)
        {
            for (LoggedHeartRateData log : result.getLoggedHeartRateList())
            {
                hrTimestamp.add(log.getTimestamp().toEpochSecond(ZoneOffset.UTC));
            }
        }

        if(result.getLoggedBBIList() != null)
        {
            for (LoggedBBIData log : result.getLoggedBBIList())
            {
                bbiTimestamp.add(log.getTimestamp().toInstant(ZoneOffset.UTC).toEpochMilli());
            }
        }

        if(result.getLoggedZeroCrossingList() != null)
        {
            for (LoggedZeroCrossingData log : result.getLoggedZeroCrossingList())
            {
                zcTimestamp.add(log.getStartTimestamp().toEpochSecond(ZoneOffset.UTC));
            }
        }

        if(result.getLoggedSpo2List() != null)
        {
            for (LoggedSpo2Data log : result.getLoggedSpo2List())
            {
                spo2Timestamp.add(log.getTimestamp().toEpochSecond(ZoneOffset.UTC));
            }
        }

        if(result.getLoggedStressList() != null)
        {
            for (LoggedStressData log : result.getLoggedStressList())
            {
                stressTimestamp.add(log.getTimestamp().toEpochSecond(ZoneOffset.UTC));
            }
        }

        if(result.getLoggedRespirationList() != null)
        {
            for (LoggedRespirationData log : result.getLoggedRespirationList())
            {
                respirationTimestamp.add(log.getTimestamp().toEpochSecond(ZoneOffset.UTC));
            }
        }

        if(result.getLoggedAccelerometerList() != null)
        {
            for (LoggedAccelerometerData log : result.getLoggedAccelerometerList())
            {
                accelerometerTimestamp.add(log.getTimestamp().toInstant(ZoneOffset.UTC).toEpochMilli());
            }
        }

        if(result.getLoggedGyroscopeList() != null)
        {
            for (LoggedGyroscopeData log : result.getLoggedGyroscopeList())
            {
                gyroscopeTimestamp.add(log.getTimestamp().toInstant(ZoneOffset.UTC).toEpochMilli());
            }
        }

        mHrChart.setOnChartGestureListener(new LoggingChartGestureListener(mHrChart, null, hrTimestamp, 30));
        mBBIChart.setOnChartGestureListener(new LoggingChartGestureListener(mBBIChart, null, bbiTimestamp, 10));
        mZcChart.setOnChartGestureListener(new LoggingChartGestureListener(mZcChart, null, zcTimestamp, 30));
        mStepChart.setOnChartGestureListener(new LoggingChartGestureListener(mStepChart, null, result, 60));
        mSpo2Chart.setOnChartGestureListener(new LoggingChartGestureListener(mSpo2Chart, null, spo2Timestamp, 30));
        mStressChart.setOnChartGestureListener(new LoggingChartGestureListener(mStressChart, null, stressTimestamp, 10));
        mRespirationChart.setOnChartGestureListener(new LoggingChartGestureListener(mRespirationChart, null, respirationTimestamp, 10));
        mAccelerometerChart.setOnChartGestureListener(new LoggingChartGestureListener(mAccelerometerChart, null, accelerometerTimestamp, 10));
        mGyroscopeChart.setOnChartGestureListener(new LoggingChartGestureListener(mGyroscopeChart, null, gyroscopeTimestamp, 10));
    }

    @Override
    protected int getLayoutId()
    {
        return R.layout.fragment_logging;
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState)
    {
        // saving chart state to bundle. This will help us to recreate the chart if app is killed or need to be recreated
        super.onSaveInstanceState(outState);

        mHrChart.saveChartState(outState);
        mZcChart.saveChartState(outState);
        mBBIChart.saveChartState(outState);
        mStepChart.saveChartState(outState);
        mSpo2Chart.saveChartState(outState);
        mStressChart.saveChartState(outState);
        mRespirationChart.saveChartState(outState);
        mAccelerometerChart.saveChartState(outState);
        mGyroscopeChart.saveChartState(outState);
    }

    /**
     * Resizes the chart
     * @param chart
     * @param width
     * @param height
     */
    private void resizeChart(LineChart chart, int width, int height)
    {
        LinearLayout.LayoutParams layoutParams = (LinearLayout.LayoutParams) chart.getLayoutParams();
        layoutParams.width = width;
        layoutParams.height = height;
        chart.setLayoutParams(layoutParams);
    }

    /**
     * Listens to the chart gestures
     */
    public class LoggingChartGestureListener implements OnChartGestureListener
    {
        private final View dayChart;
        private LoggingResult loggingResult;
        private LineChart chart;

        private List<Long> timestampList;
        private int interval;
        private boolean isGenerated = false;

        private long lastHeldTimestamp;

        public LoggingChartGestureListener(LineChart chart1, DayPieChart dayPieChart, List<Long> timestampList, int interval)
        {
            chart = chart1;
            dayChart = dayPieChart;
            this.timestampList = timestampList;
            this.interval = interval;
            this.lastHeldTimestamp = System.currentTimeMillis();
        }

        public LoggingChartGestureListener(LineChart chart1, TableLayout dayPieChart, LoggingResult result, int interval)
        {
            chart = chart1;
            dayChart = dayPieChart;
            this.loggingResult = result;
            this.interval = interval;
            this.lastHeldTimestamp = System.currentTimeMillis();
        }

        @Override
        public void onChartGestureStart(MotionEvent me, ChartTouchListener.ChartGesture lastPerformedGesture) {}

        @Override
        public void onChartGestureEnd(MotionEvent me, ChartTouchListener.ChartGesture lastPerformedGesture) {}

        @Override
        public void onChartLongPressed(MotionEvent me)
        {
            long timeNow = System.currentTimeMillis();

            if(timeNow - lastHeldTimestamp > 1000)
            {
                lastHeldTimestamp = timeNow;
                return;
            }

            // finds the display size
            Display display = getActivity().getWindowManager().getDefaultDisplay();
            Point size = new Point();
            display.getSize(size);

            //Check the chart's size and then resize
            int maxHeight = 3 * size.y / 4;

            if(chart.getHeight() == maxHeight)
            {
                //already full screen, so reduce the size
                LoggingFragment.this.resizeChart(chart, chart.getWidth(), originalChartHeight);
            }
            else
            {
                // make it full screen and allow pinch zoom
                originalChartHeight = chart.getHeight();
                LoggingFragment.this.resizeChart(chart, chart.getWidth(), maxHeight);
            }
        }

        @Override
        public void onChartDoubleTapped(MotionEvent me)
        {
            if(dayChart == null)
            {
                return;
            }

            if(dayChart instanceof DayPieChart)
            {
                if(!((DayPieChart)dayChart).isCreated())
                {
                    ((DayPieChart)dayChart).createChart(this.timestampList, this.interval);
                }
            }
            else if(dayChart instanceof TableLayout && !isGenerated)
            {
                TableLayout table = (TableLayout)dayChart;
                renderStepData(loggingResult, table);
            }

            isGenerated = true;

            dayChart.setVisibility(dayChart.getVisibility() == View.GONE ? View.VISIBLE : View.GONE);
        }

        @Override
        public void onChartSingleTapped(MotionEvent me) { }

        @Override
        public void onChartFling(MotionEvent me1, MotionEvent me2, float velocityX, float velocityY) { }

        @Override
        public void onChartScale(MotionEvent me, float scaleX, float scaleY) { }

        @Override
        public void onChartTranslate(MotionEvent me, float dX, float dY) { }
    }

    private void renderStepData(LoggingResult result, TableLayout stepTable)
    {
        StepLog lastData = null;

        for(StepLog data : new ArrayList<StepLog>())
        {
            if(lastData != null && lastData.getEndTimestamp() != data.getStartTimestamp())
            {
                if(Math.abs(lastData.getEndTimestamp() - data.getStartTimestamp()) < 60)
                {
                    stepTable.addView(createSeparatorView(Color.LTGRAY, 2));
                }
                else
                {
                    stepTable.addView(createSeparatorView(Color.RED, 2));
                }
            }

            lastData = data;

            TableRow row = new TableRow(getContext());
            row.setLayoutParams(new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

            //time text view
            row.addView(createTextView(formatTimestamp(data.getEndTimestamp() * 1000, "MM/dd/yyyy HH:mm:ss")));

            // create text views with X, Y and Z axis data
            row.addView(createTextView(String.valueOf(data.getStepCount())));
            row.addView(createTextView(String.valueOf(data.getTotalSteps())));

            stepTable.addView(row);
        }

        stepTable.addView(createSeparatorView(Color.BLACK, 2));

    }

    private TableRow createSeparatorView(int color, int rows)
    {
        TableRow row = new TableRow(getContext());

        for (int i = 0; i < rows; i++)
        {
            row.addView(createColoredTextView(color));
        }

        row.setBackgroundColor(color);

        return row;
    }

    private View createColoredTextView(int color)
    {
        TextView view = new TextView(getContext());
        view.setBackgroundColor(color);
        view.setText(String.valueOf(""));
        addPadding(view);
        return view;
    }

    /**
     * Creates a text view for the given text value
     *
     * @param data
     * @return
     */
    @NonNull
    private TextView createTextView(String data)
    {
        TextView view = new TextView(getContext());
        view.setText(String.valueOf(data));
        addPadding(view);
        return view;
    }

    private void addPadding(TextView view)
    {
        view.setPadding(5, 5, 5, 5);
        view.setPadding(4, 4, 4, 4);
    }

    private String formatTimestamp(long in, String format)
    {
        String formattedDate = "";

        try
        {
            DateFormat dateFormat = new SimpleDateFormat(format + "  ");
            dateFormat.setTimeZone(TimeZone.getDefault());
            formattedDate = dateFormat.format(new Date(in));
        }
        catch (Exception e)
        {
            //in case of exception, send the same long timestamp as a string
            formattedDate = String.valueOf(in);
        }

        return formattedDate;
    }
}
