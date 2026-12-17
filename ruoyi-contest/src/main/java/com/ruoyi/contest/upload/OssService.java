package com.ruoyi.contest.upload;

import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Base64;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.TimeZone;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.system.service.ISysConfigService;
import com.aliyuncs.DefaultAcsClient;
import com.aliyuncs.IAcsClient;
import com.aliyuncs.profile.DefaultProfile;
import com.aliyuncs.sts.model.v20150401.AssumeRoleRequest;
import com.aliyuncs.sts.model.v20150401.AssumeRoleResponse;

/**
 * 作品文件上传服务 · 高并发直传架构
 * 核心：应用服务器只签发上传凭证，文件由前端直传对象存储（OSS），大流量不经应用服务器。
 * 支持两种凭证：STS 临时凭证（前端 ali-oss 分片断点续传）/ PostObject 政策签名（表单直传）。
 * 另提供 local 模式（服务器中转）用于无 OSS 时本地联调。
 */
@Service
public class OssService
{
    @Autowired private ISysConfigService configService;

    private String cfg(String key, String def)
    {
        String v = configService.selectConfigByKey(key);
        return StringUtils.isNotBlank(v) ? v.trim() : def;
    }

    public String mode() { return cfg("contest.upload.mode", "local"); }

    private long maxSizeBytes()
    {
        try { return Long.parseLong(cfg("contest.oss.maxSizeMB", "500")) * 1024 * 1024; }
        catch (Exception e) { return 500L * 1024 * 1024; }
    }

    /** 当前学校/赛事独立上传目录 */
    private String currentDir() {
        String base = cfg("contest.oss.dir", "contest/");
        if (!base.endsWith("/")) base += "/";
        return base + com.ruoyi.contest.tenant.SchoolContext.getSchoolCode() + "/" + com.ruoyi.contest.tenant.SchoolContext.getContestCode() + "/";
    }

    /** 下发前端上传配置（不含密钥） */
    public Map<String, Object> publicConfig()
    {
        Map<String, Object> r = new HashMap<>();
        r.put("mode", mode());
        r.put("region", cfg("contest.oss.region", "oss-cn-beijing"));
        r.put("bucket", cfg("contest.oss.bucket", ""));
        r.put("endpoint", cfg("contest.oss.endpoint", "oss-cn-beijing.aliyuncs.com"));
        r.put("dir", currentDir());
        r.put("cdnPrefix", cfg("contest.oss.cdnPrefix", ""));
        r.put("maxSizeMB", cfg("contest.oss.maxSizeMB", "500"));
        return r;
    }

    /** STS 临时凭证：前端 ali-oss 用其做分片断点续传直传 */
    public Map<String, Object> sts()
    {
        if (!"oss".equalsIgnoreCase(mode())) throw new ServiceException("当前为本地上传模式，无需 OSS 凭证");
        String region = cfg("contest.oss.region", "oss-cn-beijing");
        String stsRegion = cfg("contest.oss.stsRegion", "cn-beijing"); // STS 与 OSS 地域编码不同，分开配置
        String ak = cfg("contest.oss.accessKeyId", "");
        String sk = cfg("contest.oss.accessKeySecret", "");
        String roleArn = cfg("contest.oss.roleArn", "");
        if (StringUtils.isBlank(ak) || StringUtils.isBlank(sk) || StringUtils.isBlank(roleArn))
            throw new ServiceException("OSS 未配置完整（accessKeyId/accessKeySecret/roleArn）");
        long expire = Long.parseLong(cfg("contest.oss.expireSeconds", "3600"));
        try
        {
            DefaultProfile profile = DefaultProfile.getProfile(stsRegion, ak, sk);
            IAcsClient client = new DefaultAcsClient(profile);
            AssumeRoleRequest req = new AssumeRoleRequest();
            req.setSysRegionId(stsRegion);
            req.setRoleArn(roleArn);
            req.setRoleSessionName("contest-upload");
            req.setDurationSeconds(expire);
            // 限定只能上传到指定目录，最小权限
            String bucket = cfg("contest.oss.bucket", "");
            String dir = currentDir();
            req.setPolicy("{\"Version\":\"1\",\"Statement\":[{\"Effect\":\"Allow\",\"Action\":[\"oss:PutObject\",\"oss:InitiateMultipartUpload\",\"oss:UploadPart\",\"oss:CompleteMultipartUpload\",\"oss:AbortMultipartUpload\",\"oss:ListParts\"],\"Resource\":[\"acs:oss:*:*:" + bucket + "/" + dir + "*\"]}]}");
            AssumeRoleResponse resp = client.getAcsResponse(req);
            AssumeRoleResponse.Credentials c = resp.getCredentials();
            Map<String, Object> r = new HashMap<>();
            r.put("accessKeyId", c.getAccessKeyId());
            r.put("accessKeySecret", c.getAccessKeySecret());
            r.put("securityToken", c.getSecurityToken());
            r.put("expiration", c.getExpiration());
            r.put("region", region);
            r.put("bucket", bucket);
            r.put("endpoint", cfg("contest.oss.endpoint", "oss-cn-beijing.aliyuncs.com"));
            r.put("dir", dir);
            r.put("cdnPrefix", cfg("contest.oss.cdnPrefix", ""));
            return r;
        }
        catch (Exception e) { throw new ServiceException("签发 OSS 临时凭证失败：" + e.getMessage()); }
    }

    /** PostObject 政策签名：前端表单直传（无需 SDK，适合中小文件） */
    public Map<String, Object> postPolicy()
    {
        if (!"oss".equalsIgnoreCase(mode())) throw new ServiceException("当前为本地上传模式");
        String ak = cfg("contest.oss.accessKeyId", "");
        String sk = cfg("contest.oss.accessKeySecret", "");
        String bucket = cfg("contest.oss.bucket", "");
        String endpoint = cfg("contest.oss.endpoint", "oss-cn-beijing.aliyuncs.com");
        String dir = currentDir();
        if (StringUtils.isBlank(ak) || StringUtils.isBlank(sk) || StringUtils.isBlank(bucket))
            throw new ServiceException("OSS 未配置完整");
        long expireSec = Long.parseLong(cfg("contest.oss.expireSeconds", "3600"));
        long expireMs = System.currentTimeMillis() + expireSec * 1000;
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'");
        sdf.setTimeZone(TimeZone.getTimeZone("UTC"));
        String expiration = sdf.format(new Date(expireMs));
        String policy = "{\"expiration\":\"" + expiration + "\",\"conditions\":[[\"content-length-range\",0," + maxSizeBytes() + "],[\"starts-with\",\"$key\",\"" + dir + "\"],{\"bucket\":\"" + bucket + "\"}]}";
        String policyBase64 = Base64.getEncoder().encodeToString(policy.getBytes(StandardCharsets.UTF_8));
        String signature = hmacSha1(sk, policyBase64);
        Map<String, Object> r = new HashMap<>();
        r.put("accessId", ak);
        r.put("policy", policyBase64);
        r.put("signature", signature);
        r.put("dir", dir);
        r.put("host", "https://" + bucket + "." + endpoint);
        r.put("expire", expireMs / 1000);
        r.put("cdnPrefix", cfg("contest.oss.cdnPrefix", ""));
        return r;
    }

    private static String hmacSha1(String key, String data)
    {
        try
        {
            Mac mac = Mac.getInstance("HmacSHA1");
            mac.init(new SecretKeySpec(key.getBytes(StandardCharsets.UTF_8), "HmacSHA1"));
            return Base64.getEncoder().encodeToString(mac.doFinal(data.getBytes(StandardCharsets.UTF_8)));
        }
        catch (Exception e) { throw new ServiceException("签名失败：" + e.getMessage()); }
    }
}
