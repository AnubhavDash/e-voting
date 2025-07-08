/*
 * (c) Copyright 2025 Swiss Post Ltd.
 */
import {Component, Input} from '@angular/core';
import {ContentElementAlertComponent} from "../content-element-alert/content-element-alert.component";
import {DynamicHeadingComponent} from "@vp/shared-ui-components";
import {TranslateTextPipe} from "e-voting-libraries-ui-kit";
import {ContentElementContainerComponent} from "../content-element-container/content-element-container.component";
import {ContentElementParagraphComponent} from "../content-element-paragraph/content-element-paragraph.component";
import {
	ContentElement,
	isAlertContentElement,
	isButtonContentElement,
	isButtonGridContentElement,
	isContainerContentElement,
	isHeadingContentElement,
	isParagraphContentElement
} from "@vp/landing-page-utils-types";
import {ContentElementButtonGridComponent} from "../content-element-button-grid/content-element-button-grid.component";
import {ContentElementButtonComponent} from "../content-element-button/content-element-button.component";


@Component({
	selector: 'vp-content-element',
	standalone: true,
	templateUrl: './content-element.component.html',
	imports: [
		DynamicHeadingComponent,
		TranslateTextPipe,
		ContentElementAlertComponent,
		ContentElementContainerComponent,
		ContentElementParagraphComponent,
		ContentElementButtonGridComponent,
		ContentElementButtonComponent
	]
})
export class ContentElementComponent {
	@Input({ required: true }) contentElement!: ContentElement;
	readonly isHeadingContentElement = isHeadingContentElement;
	readonly isParagraphContentElement = isParagraphContentElement;
	readonly isAlertContentElement = isAlertContentElement;
	readonly isContainerContentElement = isContainerContentElement;
	readonly isButtonGridContentElement = isButtonGridContentElement;
	readonly isButtonContentElement = isButtonContentElement;
}