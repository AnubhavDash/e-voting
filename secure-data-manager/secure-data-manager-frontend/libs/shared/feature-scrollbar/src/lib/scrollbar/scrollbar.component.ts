/*
 * (c) Copyright 2024 Swiss Post Ltd.
 */
import {
  AfterViewInit,
  Component,
  ElementRef,
  ViewChild,
} from '@angular/core';
import SimpleBar from 'simplebar';

@Component({
  selector: 'sdm-scrollbar',
  standalone: true,
  templateUrl: './scrollbar.component.html',
})
export class ScrollbarComponent implements AfterViewInit {
  @ViewChild('scrollable') private scrollableRef: ElementRef | undefined;

  ngAfterViewInit(): void {
    new SimpleBar(this.scrollableRef?.nativeElement);
  }
}
