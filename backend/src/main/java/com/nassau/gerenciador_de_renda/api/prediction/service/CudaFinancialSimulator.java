package com.nassau.gerenciador_de_renda.api.prediction.service;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import jcuda.Pointer;
import jcuda.Sizeof;
import jcuda.driver.*;
import org.springframework.stereotype.Service;
import java.math.BigDecimal;

import static jcuda.driver.JCudaDriver.*;

@Service
public class CudaFinancialSimulator {

    private CUcontext context;
    private CUmodule module;
    private CUfunction function;

    private static final int NUM_SIMS = 100000;

    @PostConstruct
    public void init() {
        setExceptionsEnabled(true);
        cuInit(0);

        CUdevice device = new CUdevice();
        cuDeviceGet(device, 0);

        context = new CUcontext();
        cuCtxCreate(context, 0, device);

        module = new CUmodule();
        String ptxPath = "backend/src/main/resources/kernels/financial_curand.ptx";
        cuModuleLoad(module, ptxPath);

        function = new CUfunction();
        cuModuleGetFunction(function, module, "calculateWithCurand");
    }

    public synchronized float[] runSimulation(float startAmount, float monthlyDeposit, int months) {
        cuCtxSetCurrent(context);

        float[] results = new float[NUM_SIMS];

        CUdeviceptr d_results = new CUdeviceptr();
        cuMemAlloc(d_results, (long) NUM_SIMS * Sizeof.FLOAT);

        long seed = System.currentTimeMillis();

        Pointer kernelParams = Pointer.to(
                Pointer.to(d_results),
                Pointer.to(new long[]{seed}),
                Pointer.to(new float[]{startAmount}),
                Pointer.to(new float[]{monthlyDeposit}),
                Pointer.to(new int[]{months}),
                Pointer.to(new int[]{NUM_SIMS})
        );

        int blockSize = 256;
        int gridSize = (NUM_SIMS + blockSize - 1) / blockSize;

        cuLaunchKernel(function, gridSize, 1, 1, blockSize, 1, 1,
                0, null, kernelParams, null);

        cuCtxSynchronize();
        cuMemcpyDtoH(Pointer.to(results), d_results, (long) NUM_SIMS * Sizeof.FLOAT);

        cuMemFree(d_results);

        return results;
    }

    public BigDecimal findRequiredMonthlyContribution(float startAmount, float targetAmount, int months) {
        float low = 0;
        float high = targetAmount;
        float bestGuess = high;

        for (int i = 0; i < 20; i++) {
            float mid = (low + high) / 2;

            float[] results = runSimulation(startAmount, mid, months);

            int successCount = 0;
            for(float val : results) {
                if(val >= targetAmount) successCount++;
            }
            double probability = (double) successCount / results.length;

            if (probability >= 0.90) {
                bestGuess = mid;
                high = mid;
            } else {
                low = mid;
            }
        }
        return BigDecimal.valueOf(bestGuess);
    }

    @PreDestroy
    public void cleanup() {
        if (context != null) {
            cuCtxDestroy(context);
        }
    }
}