/*
 * (c) Copyright 2024 Swiss Post Ltd.
 */
import { NgIf } from '@angular/common';
import {
  AfterViewInit,
  Component,
  Input,
  ElementRef,
  ViewChild,
} from '@angular/core';
import SimpleBar from 'simplebar';

@Component({
  selector: 'sdm-scrollbar',
  standalone: true,
  imports: [NgIf],
  templateUrl: './scrollbar.component.html',
})
export class ScrollbarComponent implements AfterViewInit {
  @Input() maxHeight: string = '100%';
  @ViewChild('scrollable') private scrollableRef: ElementRef | undefined;
  constructor() {}

  ngAfterViewInit(): void {
    new SimpleBar(this.scrollableRef?.nativeElement);
  }
}
