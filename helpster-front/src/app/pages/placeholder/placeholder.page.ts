import { Component, computed, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ActivatedRoute } from '@angular/router';

@Component({
  selector: 'app-placeholder-page',
  standalone: true,
  imports: [CommonModule],
  templateUrl: './placeholder.page.html',
  styleUrl: './placeholder.page.scss',
})
export class PlaceholderPageComponent {
  private readonly route = inject(ActivatedRoute);

  readonly title = computed(() => String(this.route.snapshot.data['title'] ?? 'Coming soon'));
  readonly subtitle = computed(() =>
    String(this.route.snapshot.data['subtitle'] ?? 'This section has not been implemented yet.')
  );
}


