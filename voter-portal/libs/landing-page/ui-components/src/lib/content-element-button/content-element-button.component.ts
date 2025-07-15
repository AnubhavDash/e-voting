/*
 * (c) Copyright 2025 Swiss Post Ltd.
 */
import {IconComponent} from "@vp/shared-ui-components";
import {Component, Input} from '@angular/core';
import {TranslateTextPipe} from "e-voting-libraries-ui-kit";
import {ButtonItemContentElement} from "@vp/landing-page-utils-types";
import {NgClass, NgTemplateOutlet} from "@angular/common";

@Component({
	selector: 'vp-content-element-button',
	standalone: true,
	imports: [
		TranslateTextPipe,
		IconComponent,
		NgClass,
		NgTemplateOutlet
	],
	templateUrl: './content-element-button.component.html'
})
export class ContentElementButtonComponent {
	@Input({ required: true }) element!: ButtonItemContentElement;
	@Input({ required: false }) secondary: boolean = false;
	@Input({ required: false }) grid: boolean = false;
	@Input({ required: false }) disabled: boolean = false;
}
