package com.garmin.garminhealth.ui.charts;

import android.content.Context;
import android.graphics.Color;
import android.os.Bundle;
import android.util.AttributeSet;

import com.garmin.garminhealth.R;
import com.garmin.garminhealth.ui.sync.LoggingFragment;
import com.garmin.health.customlog.LoggedGyroscopeData;
import com.garmin.health.customlog.LoggingResult;

import com.github.mikephil.charting.data.Entry;
import com.github.mikephil.charting.data.LineDataSet;
import com.github.mikephil.charting.utils.ColorTemplate;

import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;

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
 * Created by jacksoncol on 10/25/18.
 */
public class GyroscopeLoggingChart extends GHLineChart
{
    private static final String X_CHART_ENTRIES = "X_CHART_ENTRIES";
    private static final String Y_CHART_ENTRIES = "Y_CHART_ENTRIES";
    private static final String Z_CHART_ENTRIES = "Z_CHART_ENTRIES";
    private static final String GYROSCOPE_CHART_LABELS = "GYROSCOPE_CHART_LABELS";

    public GyroscopeLoggingChart(Context context)
    {
        super(context);
    }

    public GyroscopeLoggingChart(Context context, AttributeSet attrs)
    {
        super(context, attrs);
    }

    public GyroscopeLoggingChart(Context context, AttributeSet attrs, int defStyle)
    {
        super(context, attrs, defStyle);
    }

    @Override
    public void createChart(Bundle savedInstanceState, long appStartTime)
    {
        long startTime = appStartTime;

        if(savedInstanceState != null)
        {
            List<Entry> xEntries;
            List<Entry> yEntries;
            List<Entry> zEntries;

            List<String> labels;

            if(startTime < 0)
            {
                LoggingResult result = savedInstanceState.getParcelable(LoggingFragment.LOGGING_RESULT);

                if(result != null && result.getLoggedGyroscopeList() != null && !result.getLoggedGyroscopeList().isEmpty())
                {
                    startTime = result.getLoggedGyroscopeList().get(0).getTimestamp()
                            .atZone(ZoneOffset.UTC)
                            .withZoneSameInstant(ZoneId.systemDefault())
                            .toInstant()
                            .toEpochMilli();

                    LineDataSet xDataSet = createDataSet(null, getContext().getString(R.string.x_gyro_dataset), Color.GREEN);
                    LineDataSet yDataSet = createDataSet(null, getContext().getString(R.string.y_gyro_dataset), ColorTemplate.getHoloBlue());
                    LineDataSet zDataSet = createDataSet(null, getContext().getString(R.string.z_gyro_dataset), Color.CYAN);

                    List<LineDataSet> lineDataSets = new ArrayList<>();

                    lineDataSets.add(xDataSet);
                    lineDataSets.add(yDataSet);
                    lineDataSets.add(zDataSet);

                    createGHChart(null, lineDataSets, startTime);

                    for(LoggedGyroscopeData log : result.getLoggedGyroscopeList())
                    {
                        updateChart(new ChartData(log), log.getTimestamp()
                                .atZone(ZoneOffset.UTC)
                                .withZoneSameInstant(ZoneId.systemDefault())
                                .toInstant()
                                .toEpochMilli());
                    }
                }
                else
                {
                    setVisibility(GONE);
                }
            }
            else
            {
                xEntries = savedInstanceState.getParcelableArrayList(X_CHART_ENTRIES);
                yEntries = savedInstanceState.getParcelableArrayList(Y_CHART_ENTRIES);
                zEntries = savedInstanceState.getParcelableArrayList(Z_CHART_ENTRIES);
                labels = savedInstanceState.getStringArrayList(GYROSCOPE_CHART_LABELS);

                LineDataSet xDataSet = createDataSet(xEntries, getContext().getString(R.string.x_gyro_dataset), Color.GREEN);
                LineDataSet yDataSet = createDataSet(yEntries, getContext().getString(R.string.y_gyro_dataset), ColorTemplate.getHoloBlue());
                LineDataSet zDataSet = createDataSet(zEntries, getContext().getString(R.string.z_gyro_dataset), Color.CYAN);

                List<LineDataSet> lineDataSets = new ArrayList<>();

                lineDataSets.add(xDataSet);
                lineDataSets.add(yDataSet);
                lineDataSets.add(zDataSet);

                createGHChart(labels, lineDataSets, startTime);

                setMaxVisibleValueCount(100);
            }
        }
    }

    @Override
    public void updateChart(ChartData result, long updateTime)
    {
        if(result != null && result.getLog() != null && result.getLog() instanceof LoggedGyroscopeData)
        {
            LoggedGyroscopeData log = (LoggedGyroscopeData) result.getLog();
            
            updateDataSet(new ChartData(Math.round(log.getXValue()), log.getTimestamp()
                    .atZone(ZoneOffset.UTC)
                    .withZoneSameInstant(ZoneId.systemDefault())
                    .toInstant()
                    .toEpochMilli()),
                    getContext().getString(R.string.x_gyro_dataset));
            updateDataSet(new ChartData(Math.round(log.getYValue()), log.getTimestamp()
                    .atZone(ZoneOffset.UTC)
                    .withZoneSameInstant(ZoneId.systemDefault())
                    .toInstant()
                    .toEpochMilli()),
                    getContext().getString(R.string.y_gyro_dataset));
            updateDataSet(new ChartData(Math.round(log.getZValue()), log.getTimestamp()
                    .atZone(ZoneOffset.UTC)
                    .withZoneSameInstant(ZoneId.systemDefault())
                    .toInstant()
                    .toEpochMilli()),
                    getContext().getString(R.string.z_gyro_dataset));
            updateGHChart(new ChartData(Math.round(log.getXValue()), log.getTimestamp()
                    .atZone(ZoneOffset.UTC)
                    .withZoneSameInstant(ZoneId.systemDefault())
                    .toInstant()
                    .toEpochMilli()));
        }
    }

    @Override
    public void saveChartState(Bundle outState)
    {
        outState.putParcelableArrayList(X_CHART_ENTRIES, getChartEntries(getContext().getString(R.string.x_gyro_dataset)));
        outState.putParcelableArrayList(Y_CHART_ENTRIES, getChartEntries(getContext().getString(R.string.y_gyro_dataset)));
        outState.putParcelableArrayList(Z_CHART_ENTRIES, getChartEntries(getContext().getString(R.string.z_gyro_dataset)));
        outState.putStringArrayList(GYROSCOPE_CHART_LABELS, getLabels());
    }
}