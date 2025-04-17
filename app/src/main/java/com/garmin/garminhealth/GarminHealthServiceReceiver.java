package com.garmin.garminhealth;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.widget.Toast;

import com.garmin.health.AbstractGarminHealth;
import com.garmin.health.GarminHealth;

/*
 * Copyright (c) 2017 Garmin International. All Rights Reserved.
 * <p/>
 * This software is the confidential and proprietary information of
 * Garmin International.
 * You shall not disclose such Confidential Information and shall
 * use it only in accordance with the terms of the license agreement
 * you entered into with Garmin International.
 * <p/>
 * Garmin International MAKES NO REPRESENTATIONS OR WARRANTIES ABOUT THE SUITABILITY OF THE
 * SOFTWARE, EITHER EXPRESS OR IMPLIED, INCLUDING BUT NOT LIMITED TO THE
 * IMPLIED WARRANTIES OF MERCHANTABILITY, FITNESS FOR A PARTICULAR
 * PURPOSE, OR NON-INFRINGEMENT. Garmin International SHALL NOT BE LIABLE FOR ANY DAMAGES
 * SUFFERED BY LICENSEE AS A RESULT OF USING, MODIFYING OR DISTRIBUTING
 * THIS SOFTWARE OR ITS DERIVATIVES.
 * <p/>
 * Created by jacksoncol on 2019-12-02.
 */
public class GarminHealthServiceReceiver extends BroadcastReceiver
{
    public static final IntentFilter INTENT_FILTER;

    static
    {
        IntentFilter filter = new IntentFilter();
        filter.addAction(AbstractGarminHealth.ACTION_SERVICE_BINDING_DIED);
        filter.addAction(AbstractGarminHealth.ACTION_SERVICE_PROCESS_DIED);

        INTENT_FILTER = new IntentFilter(filter);
    }

    @Override
    public void onReceive(Context context, Intent intent)
    {
        if(intent.getAction() != null)
        {
            switch(intent.getAction())
            {
                case AbstractGarminHealth
                        .ACTION_SERVICE_BINDING_DIED:
                    Toast.makeText(context, "Garmin Health service binding died unexpectedly.", Toast.LENGTH_LONG).show();
                    GarminHealth.restart(context);
                    break;
                case AbstractGarminHealth
                        .ACTION_SERVICE_PROCESS_DIED:
                    Toast.makeText(context, "Garmin Health service process died unexpectedly.", Toast.LENGTH_LONG).show();
                    //String license =  "EoACppbfk71Mz2cjUKTjm6Zii61uYBG6fMzNtlqkmtH+l2yznHmLbn9mN6MwRnlbI+SrWvywImrPpHOMjFnyelpN7yRHYkP04/wDxFPJ9AJtgsnwPz/TblUome77s2R1COvjEFnkd+dV7qK0foaC6ZzqiR31XebjWmDVmfQlpVS4XjPhN5NI+AOy3aj5MlP/COPTHklHKNtyL2U8q+z8+vbCG8fixngGvbVa8MaE3a1Agv2xt7B/fqtZgGZes4iFklV67GgzrA4yjMLSOBZ4hxeRVyHVT5WiqTdfxkuGwgtrW/nUUI2zD9HCE3gfgr/dILhaKuaStApZqtFm/2kqCZTTiBiYmJaorjIiCwECAwQFBgcICQoLKgkBAgMEBQcICQo=";
                    String license =  "EoAClZP9y02pfyGW3rRNWrLZpzNP64YSGE2ZqjGyj0wTi+LBCQqPZ+IQ3Puczuxns6Xty5rlmToPsqQFBwQQVcPDmaMV4UOkxAtzf6/8/LOTUbwuZjMIhYAJ00oM9DaRSQ+420KqrPf9YWHOR1ZwiB6jFoL/AYiHZgOSNm+szDycl4IqbeTxfUvuYwDDVlsBVOC0+NSV4nMC706lNieT87/J1vSVQBMDB/qCdyJ9fzXITijNVimsfNimWQb+bM7+wTUr1euv7iM0SIDh0Cup82XXzseSS1gmdbnBU7TeH3EJ2FPvf+cj1cO0g1LkngB5jEkI+ROcJvv0Z+N7x7IUiiJImRiYuLr2yzIiCwECAwQFBgcICQoLKgkBAgMEBQcICQo=";

                    GarminHealth.initialize(context, license);
                    break;
            }
        }
    }
}
