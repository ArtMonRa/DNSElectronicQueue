package com.artmonra.dns.dnselectronicqueue.system.windows.dto;

import com.artmonra.dns.dnselectronicqueue.system.windows.RegistryValueType;

public record RegistryValue(
   String name,
   RegistryValueType type,
   String data
) {
    public long asDword() {
        if (type != RegistryValueType.REG_DWORD)
            throw new IllegalStateException("Значение не является REG_DWORD");
        return Long.decode(data);
    }
}
