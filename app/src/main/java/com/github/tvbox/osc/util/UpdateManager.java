package com.github.tvbox.osc.util;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.Settings;
import android.widget.Toast;

import androidx.core.content.FileProvider;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.lzy.okgo.OkGo;
import com.lzy.okgo.callback.FileCallback;
import com.lzy.okgo.callback.StringCallback;
import com.lzy.okgo.model.Response;

import java.io.File;

/**
 * 酒店点播 - 自动更新（Gitee Release）
 * 与「酒店直播」共用 ddon900/hdtv 仓库，通过 tag 前缀 "vod-v" 区分。
 * 例如 vod-v1.6.8 -> 版本号 1.6.8，下载该 Release 的第一个 APK 附件。
 */
public class UpdateManager {
    // Gitee 仓库 releases 列表（按创建时间倒序）
    private static final String RELEASES_API =
            "https://gitee.com/api/v5/repos/ddon900/VOD/releases?per_page=30";
    private static final String TAG_PREFIX = "vod-v";

    /**
     * 检查更新。在后台请求 releases 列表，找到本应用最新版本，若高于当前版本则提示。
     */
    public static void check(final Activity activity) {
        OkGo.<String>get(RELEASES_API)
                .tag(activity)
                .execute(new StringCallback() {
                    @Override
                    public void onSuccess(Response<String> response) {
                        try {
                            JsonArray releases = JsonParser.parseString(response.body()).getAsJsonArray();
                            String latestTag = null;
                            String downloadUrl = null;
                            String body = "";
                            int latestCode = currentCode(activity);

                            for (JsonElement el : releases) {
                                JsonObject rel = el.getAsJsonObject();
                                String tag = getStr(rel, "tag_name", "");
                                if (!tag.startsWith(TAG_PREFIX)) continue;
                                int code = versionToCode(tag.substring(TAG_PREFIX.length()));
                                // Gitee 返回顺序不保证倒序，逐个比较取最高版本，避免漏掉最新包
                                if (code > latestCode) {
                                    latestCode = code;
                                    latestTag = tag;
                                    body = getStr(rel, "body", "");
                                    downloadUrl = null;
                                    JsonArray assets = rel.getAsJsonArray("assets");
                                    if (assets != null && assets.size() > 0) {
                                        JsonObject a0 = assets.get(0).getAsJsonObject();
                                        String name = getStr(a0, "name", "");
                                        // 只认本应用的 APK（名称含 酒店点播/酒店影音 或 VOD），兼容旧发布附件
                                        if (name.contains("酒店点播") || name.contains("酒店影音")
                                                || name.toLowerCase().contains("vod")) {
                                            downloadUrl = getStr(a0, "browser_download_url", "");
                                        }
                                    }
                                }
                            }
                            if (latestTag != null && downloadUrl != null && !downloadUrl.isEmpty()) {
                                showUpdateDialog(activity, latestTag.substring(TAG_PREFIX.length()), body, downloadUrl);
                            }
                        } catch (Throwable t) {
                            // 检查失败不影响正常使用，静默处理
                        }
                    }

                    @Override
                    public void onError(Response<String> response) {
                        // 网络不可达时静默处理
                    }
                });
    }

    private static void showUpdateDialog(final Activity activity, String version, String body, final String url) {
        String msg = "发现新版本 " + version + "\n\n" + (body == null ? "" : body);
        if (msg.length() > 500) msg = msg.substring(0, 500) + "\n…";
        new AlertDialog.Builder(activity)
                .setTitle("酒店点播 更新")
                .setMessage(msg)
                .setPositiveButton("立即更新", (dialog, which) -> download(activity, url))
                .setNegativeButton("稍后", null)
                .show();
    }

    private static void download(final Activity activity, final String url) {
        String dir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS).getAbsolutePath();
        String fileName = "酒店点播-update.apk";
        OkGo.<File>get(url)
                .tag(activity)
                .execute(new FileCallback(dir, fileName) {
                    @Override
                    public void onSuccess(Response<File> response) {
                        install(activity, response.body());
                    }

                    @Override
                    public void onError(Response<File> response) {
                        Toast.makeText(activity, "下载失败，请检查网络", Toast.LENGTH_LONG).show();
                    }
                });
    }

    private static void install(Activity activity, File apk) {
        try {
            Intent intent = new Intent(Intent.ACTION_VIEW);
            Uri uri;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                uri = FileProvider.getUriForFile(activity, activity.getPackageName() + ".fileprovider", apk);
                intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            } else {
                uri = Uri.fromFile(apk);
            }
            intent.setDataAndType(uri, "application/vnd.android.package-archive");
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            activity.startActivity(intent);
        } catch (Throwable t) {
            Toast.makeText(activity, "安装失败，请手动打开下载目录", Toast.LENGTH_LONG).show();
        }
    }

    private static int currentCode(Context context) {
        try {
            android.content.pm.PackageInfo pi = context.getPackageManager()
                    .getPackageInfo(context.getPackageName(), 0);
            return pi.versionCode;
        } catch (Exception e) {
            return 0;
        }
    }

    private static int versionToCode(String v) {
        try {
            String[] parts = v.split("\\.");
            int major = parts.length > 0 ? Integer.parseInt(parts[0]) : 0;
            int minor = parts.length > 1 ? Integer.parseInt(parts[1]) : 0;
            int patch = parts.length > 2 ? Integer.parseInt(parts[2]) : 0;
            return major * 100 + minor * 10 + patch;
        } catch (Exception e) {
            return 0;
        }
    }

    private static String getStr(JsonObject obj, String key, String def) {
        JsonElement e = obj.get(key);
        return (e != null && !e.isJsonNull()) ? e.getAsString() : def;
    }
}
