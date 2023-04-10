package com.garmin.garminhealth.ui.charts;

import android.content.Context;
import android.graphics.Color;
import android.os.Bundle;
import android.util.AttributeSet;
import com.garmin.garminhealth.R;
import com.garmin.garminhealth.ui.sync.LoggingFragment;
import com.garmin.health.customlog.LoggedSpo2Data;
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
 * Created by jacksoncol on 2/8/19.
 */
public class SpO2LoggingChart extends GHLineChart
{
    private static final String SPO2_CHART_ENTRIES = "PULSE_OX_CHART_ENTRIES";
    private static final String SPO2_CONFIDENCE_ENTRIES = "SPO2_CONFIDENCE_ENTRIES";
    private static final String SPO2_CHART_LABELS = "PULSE_OX_CHART_LABELS";

    public SpO2LoggingChart(Context context)
    {
        super(context);
    }

    public SpO2LoggingChart(Context context, AttributeSet attrs)
    {
        super(context, attrs);
    }

    public SpO2LoggingChart(Context context, AttributeSet attrs, int defStyle)
    {
        super(context, attrs, defStyle);
    }

    @Override
    public void createChart(Bundle savedInstanceState, long appStartTime)
    {
        long startTime = appStartTime;

        if(savedInstanceState != null)
        {
            List<Entry> entries;
            List<Entry> confidenceEntries;
            List<String> labels;

            if(startTime < 0)
            {
                LoggingResult result = savedInstanceState.getParcelable(LoggingFragment.LOGGING_RESULT);

                if(result != null && result.getLoggedSpo2List() != null && !result.getLoggedSpo2List().isEmpty())
                {
                    startTime = result.getLoggedSpo2List().get(0).getTimestamp()
                            .atZone(ZoneOffset.UTC)
                            .withZoneSameInstant(ZoneId.systemDefault())
                            .toInstant()
                            .toEpochMilli();

                    LineDataSet dataSet = createDataSet(null, getContext().getString(R.string.pulse_ox_logging_dataset), ColorTemplate.getHoloBlue());
                    LineDataSet confidenceSet = createDataSet(null, getContext().getString(R.string.spo2_confidence), Color.MAGENTA);

                    List<LineDataSet> lineDataSets = new ArrayList<>();

                    lineDataSets.add(dataSet);
                    lineDataSets.add(confidenceSet);

                    createGHChart(null, lineDataSets, startTime);

                    for(LoggedSpo2Data log : result.getLoggedSpo2List())
                    {
                        updateChart(new ChartData(log.getSpO2Reading() == null ? -1 : log.getSpO2Reading(),
                                        log.getTimestamp()
                                            .atZone(ZoneOffset.UTC)
                                            .withZoneSameInstant(ZoneId.systemDefault())
                                            .toInstant()
                                            .toEpochMilli()),
                                        log.getTimestamp()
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
                entries = savedInstanceState.getParcelableArrayList(SPO2_CHART_ENTRIES);
                confidenceEntries = savedInstanceState.getParcelableArrayList(SPO2_CONFIDENCE_ENTRIES);
                labels = savedInstanceState.getStringArrayList(SPO2_CHART_LABELS);

                LineDataSet dataSet = createDataSet(entries, getContext().getString(R.string.pulse_ox_logging_dataset), ColorTemplate.getHoloBlue());
                LineDataSet confidenceSet = createDataSet(confidenceEntries, getContext().getString(R.string.spo2_confidence), Color.MAGENTA);

                List<LineDataSet> lineDataSets = new ArrayList<>();

                lineDataSets.add(dataSet);
                lineDataSets.add(confidenceSet);

                createGHChart(labels, lineDataSets, startTime);
            }
        }
    }

    @Override
    public void updateChart(ChartData result, long updateTime)
    {
        if(result != null)
        {
            updateDataSet(result, getContext().getString(R.string.pulse_ox_logging_dataset));
            updateDataSet(result, getContext().getString(R.string.spo2_confidence));
            updateGHChart(result);
        }
    }

    @Override
    public void saveChartState(Bundle outState)
    {
        outState.putParcelableArrayList(SPO2_CHART_ENTRIES, getChartEntries(getContext().getString(R.string.pulse_ox_logging_dataset)));
        outState.putParcelableArrayList(SPO2_CONFIDENCE_ENTRIES, getChartEntries(getContext().getString(R.string.spo2_confidence)));
        outState.putStringArrayList(SPO2_CHART_LABELS, getLabels());
    }
}
