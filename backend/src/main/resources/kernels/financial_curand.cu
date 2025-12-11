#include <curand_kernel.h>

#define MIN_RATE 0.005f
#define MAX_RATE 0.015f

extern "C" { 

__global__ void calculateWithCurand(float *results, unsigned long long seed, float startAmount, float monthlyDeposit, int months, int numSimulations) {
    int i = blockIdx.x * blockDim.x + threadIdx.x;

    if (i < numSimulations) {
        curandState state;
        curand_init(seed, i, 0, &state);

        float currentBalance = startAmount;

        for (int m = 0; m < months; m++) {
            float random01 = curand_uniform(&state);

            float currentMonthRate = MIN_RATE + random01 * (MAX_RATE - MIN_RATE);

            currentBalance = currentBalance * (1.0f + currentMonthRate);
            currentBalance += monthlyDeposit;
        }

        results[i] = currentBalance;
    }
}

}