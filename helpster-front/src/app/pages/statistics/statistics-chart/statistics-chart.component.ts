import {
  AfterViewInit,
  Component,
  ElementRef,
  Input,
  OnChanges,
  OnDestroy,
  SimpleChanges,
  ViewChild,
} from '@angular/core';
import { CommonModule } from '@angular/common';
import { Chart, ChartDataset, ChartOptions, ChartType, registerables } from 'chart.js';

Chart.register(...registerables);

@Component({
  selector: 'app-statistics-chart',
  standalone: true,
  imports: [CommonModule],
  template: `
    <article class="chart-card">
      <div class="chart-card__header">
        <div>
          <h3>{{ title }}</h3>
          <p *ngIf="subtitle">{{ subtitle }}</p>
        </div>
      </div>
      <div class="chart-card__body">
        <canvas #canvas></canvas>
        <div class="chart-card__empty" *ngIf="isEmpty">{{ emptyMessage }}</div>
      </div>
    </article>
  `,
  styleUrl: './statistics-chart.component.scss',
})
export class StatisticsChartComponent implements AfterViewInit, OnChanges, OnDestroy {
  @Input() title = '';
  @Input() subtitle = '';
  @Input() type: ChartType = 'bar';
  @Input() labels: string[] = [];
  @Input() datasets: ChartDataset[] = [];
  @Input() emptyMessage = 'No data for the selected period.';

  @ViewChild('canvas') private readonly canvas?: ElementRef<HTMLCanvasElement>;

  private chart?: Chart;
  private viewReady = false;

  get isEmpty(): boolean {
    return this.datasets.every((dataset) =>
      (dataset.data ?? []).every((value) => Number(value ?? 0) === 0),
    );
  }

  ngAfterViewInit(): void {
    this.viewReady = true;
    this.renderChart();
  }

  ngOnChanges(_changes: SimpleChanges): void {
    if (this.viewReady) {
      this.renderChart();
    }
  }

  ngOnDestroy(): void {
    this.chart?.destroy();
  }

  private renderChart(): void {
    const canvas = this.canvas?.nativeElement;
    if (!canvas) {
      return;
    }

    this.chart?.destroy();
    this.chart = new Chart(canvas, {
      type: this.type,
      data: {
        labels: this.labels,
        datasets: this.datasets,
      },
      options: this.buildOptions(),
    });
  }

  private buildOptions(): ChartOptions {
    const base: ChartOptions = {
      responsive: true,
      maintainAspectRatio: false,
      plugins: {
        legend: {
          display: this.type === 'doughnut' || this.datasets.length > 1,
          labels: {
            color: '#d7dbff',
          },
        },
      },
    };

    if (this.type === 'doughnut') {
      return base;
    }

    return {
      ...base,
      scales: {
        x: {
          ticks: { color: '#d7dbff' },
          grid: { color: 'rgba(255, 255, 255, 0.08)' },
        },
        y: {
          beginAtZero: true,
          ticks: {
            color: '#d7dbff',
            precision: 0,
          },
          grid: { color: 'rgba(255, 255, 255, 0.08)' },
        },
      },
    };
  }
}
