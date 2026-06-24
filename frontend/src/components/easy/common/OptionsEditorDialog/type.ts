import { IdLabelList } from '../../core/types';

export type OpFunction = (item: IdLabelList[0]) => Promise<void>;
