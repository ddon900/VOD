package com.github.tvbox.osc.base;

import android.app.Activity;
import android.text.TextUtils;
import androidx.multidex.MultiDexApplication;

import com.github.tvbox.osc.bean.VodInfo;
import com.github.tvbox.osc.callback.EmptyCallback;
import com.github.tvbox.osc.callback.LoadingCallback;
import com.github.tvbox.osc.data.AppDataManager;
import com.github.tvbox.osc.server.ControlManager;
import com.github.tvbox.osc.util.AppManager;
import com.github.tvbox.osc.util.EpgUtil;
import com.github.tvbox.osc.util.FileUtils;
import com.github.tvbox.osc.util.HawkConfig;
import com.github.tvbox.osc.util.LOG;
import com.github.tvbox.osc.util.OkGoHelper;
import com.github.tvbox.osc.util.PlayerHelper;
import com.kingja.loadsir.core.LoadSir;
import com.orhanobut.hawk.Hawk;
import com.p2p.P2PClass;
import com.whl.quickjs.android.QuickJSLoader;
import com.github.catvod.crawler.JsLoader;

import me.jessyan.autosize.AutoSizeConfig;
import me.jessyan.autosize.unit.Subunits;

import java.util.ArrayList;

/**
 * @author pj567
 * @date :2020/12/17
 * @description:
 */
public class App extends MultiDexApplication {
    private static App instance;

    private static final String BUILTIN_API_URL = "https://raw.giteeusercontent.com/ddon900/al/raw/master/jd.json";
    private static final String BUILTIN_LIVE_API_URL = "https://raw.giteeusercontent.com/ddon900/al/raw/master/jd.txt";
    private static final int HOTEL_DEFAULTS_VERSION = 1;

    private static P2PClass p;
    public static String burl;
    private static String dashData;

    @Override
    public void onCreate() {
        super.onCreate();
        instance = this;
        initParams();
        // OKGo
        OkGoHelper.init(); //台标获取
        EpgUtil.init();
        // 初始化Web服务器
        ControlManager.init(this);
        //初始化数据库
        AppDataManager.init();
        LoadSir.beginBuilder()
                .addCallback(new EmptyCallback())
                .addCallback(new LoadingCallback())
                .commit();
        AutoSizeConfig.getInstance().setCustomFragment(true).getUnitsManager()
                .setSupportDP(false)
                .setSupportSP(false)
                .setSupportSubunits(Subunits.MM);
        PlayerHelper.init();
        QuickJSLoader.init();
        FileUtils.cleanPlayerCache();
    }

    private void initParams() {
        // Hawk
        Hawk.init(this).build();
        Hawk.put(HawkConfig.DEBUG_OPEN, false);
        Hawk.put(HawkConfig.PLAYER_IS_LIVE, false);
        if (!Hawk.contains(HawkConfig.PLAY_TYPE) || Hawk.get(HawkConfig.PLAY_TYPE, 2) == 0) {
            Hawk.put(HawkConfig.PLAY_TYPE, 2);
        }
        // 酒店点播：按出厂截图预置默认设置（仅首次升级/安装时写入，之后不覆盖用户选择）
        applyHotelDefaults();
        // 内置源历史记录
        initBuiltinSources();
    }

    private void applyHotelDefaults() {
        if (Hawk.get(HawkConfig.HOTEL_DEFAULTS_VERSION, 0) >= HOTEL_DEFAULTS_VERSION) {
            return;
        }
        Hawk.put(HawkConfig.API_URL, BUILTIN_API_URL);
        Hawk.put(HawkConfig.LIVE_API_URL, BUILTIN_LIVE_API_URL);
        Hawk.put(HawkConfig.HOME_API, "天堂");
        Hawk.put(HawkConfig.HOME_REC, 0);
        Hawk.put(HawkConfig.HOME_REC_STYLE, true);
        Hawk.put(HawkConfig.SEARCH_VIEW, 0);
        Hawk.put(HawkConfig.FAST_SEARCH_MODE, true);
        Hawk.put(HawkConfig.DEFAULT_LOAD_LIVE, false);
        Hawk.put(HawkConfig.PLAY_TYPE, 2);
        Hawk.put(HawkConfig.IJK_CODEC, "硬解码");
        Hawk.put(HawkConfig.PLAY_RENDER, 0);
        Hawk.put(HawkConfig.M3U8_PURIFY, true);
        Hawk.put(HawkConfig.DANMU_OPEN, false);
        Hawk.put(HawkConfig.DANMU_API_USE_DEFAULT, true);
        Hawk.put(HawkConfig.DANMU_API, "");
        Hawk.put(HawkConfig.AUTO_SWITCH_LINE, true);
        Hawk.put(HawkConfig.DOH_URL, 0);
        Hawk.put(HawkConfig.HOTEL_DEFAULTS_VERSION, HOTEL_DEFAULTS_VERSION);
    }

    private void initBuiltinSources() {
        final String api = BUILTIN_API_URL;
        final String live = BUILTIN_LIVE_API_URL;
        if (!Hawk.contains(HawkConfig.API_URL) || TextUtils.isEmpty(Hawk.get(HawkConfig.API_URL, ""))) {
            Hawk.put(HawkConfig.API_URL, api);
        }
        if (!Hawk.contains(HawkConfig.LIVE_API_URL) || TextUtils.isEmpty(Hawk.get(HawkConfig.LIVE_API_URL, ""))) {
            Hawk.put(HawkConfig.LIVE_API_URL, live);
        }
        // 写入 API 历史，方便用户在设置里切回内置源
        ArrayList<String> apiHistory = Hawk.get(HawkConfig.API_HISTORY, new ArrayList<String>());
        if (!apiHistory.contains(api)) {
            apiHistory.add(0, api);
            Hawk.put(HawkConfig.API_HISTORY, apiHistory);
        }
        ArrayList<String> liveHistory = Hawk.get(HawkConfig.LIVE_API_HISTORY, new ArrayList<String>());
        if (!liveHistory.contains(live)) {
            liveHistory.add(0, live);
            Hawk.put(HawkConfig.LIVE_API_HISTORY, liveHistory);
        }
    }

    public static App getInstance() {
        return instance;
    }

    @Override
    public void onTerminate() {
        super.onTerminate();
        JsLoader.destroy();
    }


    private VodInfo vodInfo;
    public void setVodInfo(VodInfo vodinfo){
        this.vodInfo = vodinfo;
    }
    public VodInfo getVodInfo(){
        return this.vodInfo;
    }

    public static P2PClass getp2p() {
        try {
            if (p == null) {
                p = new P2PClass(FileUtils.getExternalCachePath());
            }
            return p;
        } catch (Exception e) {
            LOG.e(e.toString());
            return null;
        }
    }

    public Activity getCurrentActivity() {
        return AppManager.getInstance().currentActivity();
    }

    public void setDashData(String data) {
        dashData = data;
    }
    public String getDashData() {
        return dashData;
    }
}