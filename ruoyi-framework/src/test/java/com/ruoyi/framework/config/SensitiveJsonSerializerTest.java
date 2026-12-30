package com.ruoyi.framework.config;

import com.ruoyi.common.annotation.Sensitive;
import com.ruoyi.common.enums.DesensitizedType;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SensitiveJsonSerializerTest
{
    static class Payload
    {
        @Sensitive(desensitizedType = DesensitizedType.PHONE)
        public String phone;

        Payload(String phone)
        {
            this.phone = phone;
        }
    }

    @Test
    void shouldMaskSensitiveFieldWithJackson3()
    {
        JsonMapper mapper = JsonMapper.builder().build();
        String json = mapper.writeValueAsString(new Payload("13812345678"));
        assertEquals("{\"phone\":\"138****5678\"}", json);
    }
}
