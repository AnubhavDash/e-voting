/*
 * (c) Copyright 2025 Swiss Post Ltd.
 */
import {Component, ContentChild, ElementRef, HostBinding, HostListener, Input} from '@angular/core';
import {RadioControlValueAccessor} from "@angular/forms";

@Component({
	selector: 'vp-answer',
	standalone: false,
	template: `
		<ng-content/>
	`
})
export class AnswerComponent {
	@HostBinding('class.active') @Input() isActive?: boolean;

	@ContentChild(RadioControlValueAccessor, {read: ElementRef}) radioControl?: ElementRef<HTMLInputElement>;

	@HostListener('click')
	handleClick() {
		if (!this.radioControl) return;
		this.radioControl.nativeElement.click();
	}
}
