/*
 * (c) Copyright 2024 Swiss Post Ltd.
 */
import { Component, Input } from '@angular/core';
import { NgIf } from '@angular/common';

@Component({
  selector: 'sdm-scrollbar',
  standalone: true,
  imports: [NgIf],
  templateUrl: './scrollbar.component.html',
})
export class ScrollbarComponent {
  @Input() maxHeight: string = '100%';
  constructor() {}
}
