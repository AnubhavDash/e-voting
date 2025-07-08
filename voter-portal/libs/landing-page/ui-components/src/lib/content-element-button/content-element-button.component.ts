/*
 * (c) Copyright 2025 Swiss Post Ltd.
 */
import {Component, Input} from '@angular/core';
import {ButtonItemContentElement} from "@vp/landing-page-utils-types";
import {TranslateTextPipe} from "e-voting-libraries-ui-kit";
import {IconComponent} from "@vp/shared-ui-components";
import {NgClass} from "@angular/common";

@Component({
	selector: 'vp-content-element-button',
	standalone: true,
	imports: [
		TranslateTextPipe,
		IconComponent,
		NgClass
	],
	templateUrl: './content-element-button.component.html'
})
export class ContentElementButtonComponent {
	@Input({ required: true }) element!: ButtonItemContentElement;
	@Input({ required: false }) secondary: boolean = false;
	@Input({ required: false }) fill: boolean = false;
}
