package com.victor.victorcria;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Reagenda a checagem de atualização após reiniciar o celular
 *  ou atualizar o próprio app. */
public class UpdateBootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        UpdateCheckService.schedule(context);
    }
}
