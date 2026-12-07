"""Redraw the 4U-900 duty cycle from the CSV exported by simulate.py."""
import argparse
from pathlib import Path

import matplotlib
import pandas as pd

matplotlib.use("Agg")
import matplotlib.pyplot as plt


def plot_cycle(source: Path, destination: Path) -> None:
    samples = pd.read_csv(source)
    fig, axes = plt.subplots(2, 1, figsize=(11.4, 6), sharex=True, layout="constrained")
    fig.suptitle("4U-900 Hydraulic duty cycle", x=.04, ha="left", color="#203a3b", fontsize=19)
    for axis in axes:
        axis.set_facecolor("#f3f7f7")
        axis.grid(color="#cfdddc", alpha=.65)
        axis.spines[["top", "right"]].set_visible(False)
    axes[0].plot(samples.time_s, samples.p_supply_MPa, color="#266e70", label="Supply pressure")
    axes[0].set_ylabel("Pressure (MPa)")
    axes[0].set_xlim(samples.time_s.iloc[0], samples.time_s.iloc[-1])
    axes[0].legend(loc="upper right")
    axes[1].plot(samples.time_s, samples.lift_pos_mm, color="#286b72", label="Lift stroke")
    axes[1].plot(samples.time_s, samples.unload_pos_mm, color="#b55f39", label="Unload stroke")
    axes[1].set_ylabel("Stroke (mm)")
    axes[1].set_xlabel("Time (s)")
    axes[1].legend(loc="upper left", ncol=2)
    destination.parent.mkdir(parents=True, exist_ok=True)
    fig.savefig(destination, dpi=160)
    plt.close(fig)


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--source", type=Path, default=Path("sim/results.csv"))
    parser.add_argument("--output", type=Path, default=Path("sim/working_cycle.png"))
    args = parser.parse_args()
    plot_cycle(args.source, args.output)
