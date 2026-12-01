#!/usr/bin/env python3
"""Read-only NVML probe; no third-party Python modules or device configuration.

Diagnostic only: this is not a new telemetry backend. See DIAGNOSTICO-USO-GPU.md.
"""
import argparse
import ctypes as c
import re
import sys
import time


class Utilization(c.Structure):
    _fields_ = [("gpu", c.c_uint), ("memory", c.c_uint)]


class Value(c.Union):
    _fields_ = [("dVal", c.c_double), ("uiVal", c.c_uint),
                ("ulVal", c.c_ulong), ("ullVal", c.c_ulonglong),
                ("sllVal", c.c_longlong), ("siVal", c.c_int)]


class Sample(c.Structure):
    _fields_ = [("timeStamp", c.c_ulonglong), ("sampleValue", Value)]


def bind(lib, name, args):
    function = getattr(lib, name, None)
    if function is not None:
        function.argtypes = args
        function.restype = c.c_int
    return function


def result(code):
    return {0: "SUCCESS", 3: "NOT_SUPPORTED", 4: "NO_PERMISSION",
            6: "NOT_FOUND", 7: "INSUFFICIENT_SIZE", 13: "FUNCTION_NOT_FOUND"}.get(code, "OTHER")


def read_samples(function, device):
    if function is None:
        print("SAMPLES symbol=absent")
        return None
    count, kind = c.c_uint(), c.c_int()
    # NVML_GPU_UTILIZATION_SAMPLES = 1. A null buffer asks for its size.
    code = function(device, 1, 0, c.byref(kind), c.byref(count), None)
    print("SAMPLES_SIZE rc={} status={} count={}".format(code, result(code), count.value))
    if code not in (0, 7) or not 1 <= count.value <= 4096:
        return None
    capacity = count.value
    buffer = (Sample * capacity)()
    code = function(device, 1, 0, c.byref(kind), c.byref(count), buffer)
    print("SAMPLES_READ rc={} status={} count={} type={}".format(
        code, result(code), count.value, kind.value))
    # NVML_VALUE_TYPE_UNSIGNED_INT = 1; never read another union member as uint.
    if code != 0 or kind.value != 1 or not 1 <= count.value <= capacity:
        return None
    latest = max(buffer[:count.value], key=lambda item: item.timeStamp)
    if latest.timeStamp == 0 or latest.sampleValue.uiVal > 100:
        print("SAMPLES rejected=invalid_timestamp_or_percentage")
        return None
    return latest.timeStamp, latest.sampleValue.uiVal


def probe(lib, pci):
    init = bind(lib, "nvmlInit_v2", [])
    shutdown = bind(lib, "nvmlShutdown", [])
    by_pci = bind(lib, "nvmlDeviceGetHandleByPciBusId_v2", [c.c_char_p, c.POINTER(c.c_void_p)])
    if init is None or shutdown is None or by_pci is None:
        print("RESULT NO_VERIFICADO reason=required_symbol_absent")
        return 2
    code = init()
    print("INIT rc={} status={}".format(code, result(code)))
    if code != 0:
        return 2
    try:
        device = c.c_void_p()
        code = by_pci(pci.encode("ascii"), c.byref(device))
        print("DEVICE rc={} status={}".format(code, result(code)))
        if code != 0 or not device.value:
            return 2
        direct = bind(lib, "nvmlDeviceGetUtilizationRates", [c.c_void_p, c.POINTER(Utilization)])
        samples = bind(lib, "nvmlDeviceGetSamples", [c.c_void_p, c.c_int, c.c_ulonglong,
                       c.POINTER(c.c_int), c.POINTER(c.c_uint), c.POINTER(Sample)])
        previous = None
        observed_direct = observed_advancing = False
        for index in range(5):
            print("POLL index={}".format(index + 1))
            if direct is None:
                print("DIRECT symbol=absent")
            else:
                usage = Utilization()
                code = direct(device, c.byref(usage))
                print("DIRECT rc={} status={}".format(code, result(code)))
                if code == 0 and usage.gpu <= 100:
                    observed_direct = True
                    print("DIRECT reported_gpu_percent={}".format(usage.gpu))
            current = read_samples(samples, device)
            if current is not None:
                advanced = previous is not None and current[0] > previous[0]
                observed_advancing |= advanced
                print("SAMPLES reported_gpu_percent={} timestamp_advanced={}".format(
                    current[1], int(advanced)))
            previous = current
            if index != 4:
                time.sleep(1)
        print("RESULT direct_reported={} samples_advanced={} hardware_scope=usage_only".format(
            int(observed_direct), int(observed_advancing)))
        return 0 if observed_direct or observed_advancing else 2
    finally:
        code = shutdown()
        print("SHUTDOWN rc={} status={}".format(code, result(code)))


def main():
    parser = argparse.ArgumentParser(description="Diagnostico de uso NVIDIA de solo lectura, sin sudo.")
    parser.add_argument("--pci", required=True, help="Direccion PCI de la NVIDIA, no de la Intel")
    args = parser.parse_args()
    if not re.fullmatch(r"[0-9a-fA-F]{4}:[0-9a-fA-F]{2}:[0-9a-fA-F]{2}\.[0-7]", args.pci):
        parser.error("Formato PCI requerido: 0000:04:00.0")
    if sys.platform != "linux" or c.sizeof(c.c_void_p) != 8:
        print("RESULT NO_VERIFICADO reason=requires_linux_64bit")
        return 2
    try:
        # Same installed-system path used by the demo on Debian/Ubuntu/Mint x64.
        lib = c.CDLL("/lib/x86_64-linux-gnu/libnvidia-ml.so.1")
        return probe(lib, args.pci)
    except (OSError, AttributeError):
        print("RESULT NO_VERIFICADO reason=library_or_symbol_unavailable")
        return 2


if __name__ == "__main__":
    sys.exit(main())
